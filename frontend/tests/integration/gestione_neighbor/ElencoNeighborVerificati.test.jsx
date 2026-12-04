import { act } from 'react';
import { createRoot } from 'react-dom/client';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import ElencoNeighborVerificati from '../../../src/sottosistemi/gestione_neighbor/pages/ElencoNeighborVerificati.jsx';
import {
  disattivaNeighbor,
  ottieniNeighborsVerificati,
  ottieniProfiloNeighborVerificato,
} from '../../../src/sottosistemi/gestione_neighbor/services/neighborService.js';

vi.mock('../../../src/sottosistemi/gestione_neighbor/services/neighborService.js', () => ({
  disattivaNeighbor: vi.fn(),
  ottieniNeighborsVerificati: vi.fn(),
  ottieniProfiloNeighborVerificato: vi.fn(),
}));

const neighbor = {
  codiceNeighbor: 'NB0012',
  nome: 'Ada',
  cognome: 'Rossi',
};

const secondoNeighbor = {
  codiceNeighbor: 'NB0013',
  nome: 'Bruno',
  cognome: 'Bianchi',
};

const profilo = {
  ...neighbor,
};

let container;
let root;

beforeEach(() => {
  globalThis.IS_REACT_ACT_ENVIRONMENT = true;
  container = document.createElement('div');
  document.body.append(container);
  root = createRoot(container);
  vi.mocked(ottieniNeighborsVerificati).mockResolvedValue([neighbor, secondoNeighbor]);
  vi.mocked(ottieniProfiloNeighborVerificato).mockImplementation(async (codiceNeighbor) => (
    codiceNeighbor === neighbor.codiceNeighbor ? profilo : secondoNeighbor
  ));
  vi.mocked(disattivaNeighbor).mockResolvedValue(undefined);
});

afterEach(async () => {
  if (root) {
    await act(async () => root.unmount());
    root = undefined;
  }
  container?.remove();
  container = undefined;
  globalThis.IS_REACT_ACT_ENVIRONMENT = false;
  vi.clearAllMocks();
});

async function renderElenco() {
  await act(async () => root.render(<ElencoNeighborVerificati />));
}

async function clicca(testo) {
  const pulsante = [...container.querySelectorAll('button')].find(
    (elemento) => elemento.textContent.includes(testo),
  );
  expect(pulsante).toBeDefined();
  await act(async () => pulsante.click());
}

async function cambiaValore(elemento, valore) {
  const prototipo = elemento instanceof HTMLSelectElement
    ? HTMLSelectElement.prototype
    : elemento instanceof HTMLTextAreaElement
      ? HTMLTextAreaElement.prototype
      : HTMLInputElement.prototype;
  await act(async () => {
    Object.getOwnPropertyDescriptor(prototipo, 'value').set.call(elemento, valore);
    elemento.dispatchEvent(new Event(
      elemento instanceof HTMLSelectElement ? 'change' : 'input',
      { bubbles: true },
    ));
  });
}

async function selezionaNeighbor() {
  await clicca('Ada Rossi');
  expect(container.textContent).toContain('Codice Neighbor:');
}

async function selezionaMotivo() {
  await cambiaValore(
    container.querySelector('#motivo-disattivazione'),
    'DIMISSIONI_VOLONTARIE',
  );
}

async function inviaModulo() {
  await act(async () => {
    container.querySelector('.modulo-disattivazione').dispatchEvent(
      new Event('submit', { bubbles: true, cancelable: true }),
    );
  });
}

it('elenca, filtra e apre il profilo Neighbor selezionato', async () => {
  await renderElenco();

  expect(ottieniNeighborsVerificati).toHaveBeenCalledOnce();
  expect(container.textContent).toContain('Ada Rossi');
  expect(container.textContent).toContain('Bruno Bianchi');

  await cambiaValore(container.querySelector('#filtro-neighbor-verificati'), 'nb0013');
  expect(container.textContent).not.toContain('Ada Rossi');
  expect(container.textContent).toContain('Bruno Bianchi');

  await cambiaValore(container.querySelector('#filtro-neighbor-verificati'), 'ada');
  await selezionaNeighbor();
  expect(ottieniProfiloNeighborVerificato).toHaveBeenCalledWith('NB0012');
  expect(container.querySelector('[aria-current="true"]')?.textContent).toContain('Ada Rossi');
});

it('mostra quando la ricerca non restituisce Neighbor', async () => {
  await renderElenco();
  await cambiaValore(container.querySelector('#filtro-neighbor-verificati'), 'inesistente');

  expect(container.textContent).toContain('Nessun Neighbor corrisponde alla ricerca.');
});

it('TC_C_09.1 non avvia la disattivazione senza un Neighbor selezionato', async () => {
  await renderElenco();

  expect(container.textContent).toContain(
    'Seleziona un Neighbor per avviare la disattivazione.',
  );
  expect(container.querySelector('.modulo-disattivazione')).toBeNull();
  expect(disattivaNeighbor).not.toHaveBeenCalled();
});

it('non invia la richiesta se manca il motivo di disattivazione', async () => {
  await renderElenco();
  await selezionaNeighbor();

  const motivo = container.querySelector('#motivo-disattivazione');
  const conferma = [...container.querySelectorAll('button')].find(
    (pulsante) => pulsante.textContent.includes('Conferma Disattivazione'),
  );
  expect(motivo.required).toBe(true);
  expect(motivo.value).toBe('');
  expect(conferma.disabled).toBe(true);
  expect(disattivaNeighbor).not.toHaveBeenCalled();
});

it('espone tutte le causali approvate nel menu di disattivazione', async () => {
  await renderElenco();
  await selezionaNeighbor();

  const opzioni = [...container.querySelectorAll('#motivo-disattivazione option')]
    .map((opzione) => opzione.textContent);
  expect(opzioni).toEqual([
    'Seleziona un motivo',
    'Dimissioni volontarie',
    'Inattività prolungata',
    'Violazione del regolamento',
    "Trasferimento in un'altra comunità",
    'Altro',
  ]);
});

it('TC_C_09.6 disattiva il Neighbor con note assenti e lo rimuove dall’elenco', async () => {
  await renderElenco();
  await selezionaNeighbor();
  await selezionaMotivo();
  await inviaModulo();

  expect(disattivaNeighbor).toHaveBeenCalledWith('NB0012', {
    motivoDisattivazione: 'DIMISSIONI_VOLONTARIE',
    note: '',
  });
  expect(container.querySelector('[role="status"]')?.textContent).toContain(
    'Account del Neighbor disattivato con successo.',
  );
  expect(container.textContent).not.toContain('Ada Rossi');
});

it('TC_C_09.7 invia note al limite massimo consentito', async () => {
  const note = 'n'.repeat(255);
  await renderElenco();
  await selezionaNeighbor();
  await selezionaMotivo();

  const textarea = container.querySelector('#note-disattivazione');
  expect(textarea.maxLength).toBe(255);
  await cambiaValore(textarea, note);
  expect(container.querySelector('#contatore-note-disattivazione').textContent)
    .toBe('255/255 caratteri');

  await inviaModulo();
  expect(disattivaNeighbor).toHaveBeenCalledWith('NB0012', {
    motivoDisattivazione: 'DIMISSIONI_VOLONTARIE',
    note,
  });
});

it('TC_C_09.5 limita le note e mostra l’errore 400 del server', async () => {
  vi.mocked(disattivaNeighbor).mockRejectedValueOnce(
    Object.assign(new Error('note non valide'), { status: 400 }),
  );
  await renderElenco();
  await selezionaNeighbor();
  await selezionaMotivo();
  const textarea = container.querySelector('#note-disattivazione');
  expect(textarea.maxLength).toBe(255);
  await cambiaValore(textarea, 'nota sintetica');
  await inviaModulo();

  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    'Motivo o note non validi.',
  );
  expect(container.textContent).toContain('Ada Rossi');
});

it.each([
  [401, 'La sessione non è più valida.'],
  [403, 'Non sei autorizzato'],
  [404, 'Il profilo selezionato non è più disponibile'],
  [409, 'ha una richiesta in carico'],
])('mostra il feedback corretto per la risposta HTTP %s', async (status, messaggio) => {
  vi.mocked(disattivaNeighbor).mockRejectedValueOnce(
    Object.assign(new Error('errore sintetico'), { status }),
  );
  await renderElenco();
  await selezionaNeighbor();
  await selezionaMotivo();
  await inviaModulo();

  expect(container.querySelector('[role="alert"]')?.textContent).toContain(messaggio);
  expect(container.textContent).toContain('Ada Rossi');
});

it.each([
  [
    new TypeError('rete non disponibile'),
    'Errore di rete durante disattivare l’account del Neighbor.',
  ],
  [new Error('errore imprevisto'), 'Impossibile disattivare l’account del Neighbor. Riprova.'],
])('mostra un errore non HTTP durante la disattivazione', async (errore, messaggio) => {
  vi.mocked(disattivaNeighbor).mockRejectedValueOnce(errore);
  await renderElenco();
  await selezionaNeighbor();
  await selezionaMotivo();
  await inviaModulo();

  expect(container.querySelector('[role="alert"]')?.textContent).toContain(messaggio);
  expect(container.textContent).toContain('Ada Rossi');
});

it('disabilita il modulo mentre la disattivazione è in corso', async () => {
  let completaDisattivazione;
  vi.mocked(disattivaNeighbor).mockReturnValueOnce(
    new Promise((resolve) => {
      completaDisattivazione = resolve;
    }),
  );
  await renderElenco();
  await selezionaNeighbor();
  await selezionaMotivo();
  await act(async () => {
    container.querySelector('.modulo-disattivazione').dispatchEvent(
      new Event('submit', { bubbles: true, cancelable: true }),
    );
  });

  const conferma = [...container.querySelectorAll('button')].find(
    (pulsante) => pulsante.textContent.includes('Disattivazione in corso'),
  );
  expect(conferma?.disabled).toBe(true);

  await act(async () => completaDisattivazione());
  expect(container.querySelector('[role="status"]')?.textContent).toContain(
    'Account del Neighbor disattivato con successo.',
  );
});

it('mostra un errore 404 se il profilo non è più disponibile', async () => {
  vi.mocked(ottieniProfiloNeighborVerificato).mockRejectedValueOnce(
    Object.assign(new Error('profilo rimosso'), { status: 404 }),
  );
  await renderElenco();
  await clicca('Ada Rossi');

  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    'Il profilo selezionato non è più disponibile',
  );
  expect(container.querySelector('.modulo-disattivazione')).toBeNull();
});

it('gestisce il fallimento di aggiornamento dell’elenco e deseleziona un profilo rimosso', async () => {
  await renderElenco();
  await selezionaNeighbor();
  vi.mocked(ottieniNeighborsVerificati)
    .mockRejectedValueOnce(Object.assign(new Error('vietato'), { status: 403 }))
    .mockResolvedValueOnce([]);

  await clicca('Aggiorna elenco');
  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    'Non sei autorizzato a gestire i Neighbor di questa comunità.',
  );

  await clicca('Aggiorna elenco');
  expect(container.textContent).toContain('Non ci sono Neighbor verificati.');
  expect(container.textContent).not.toContain('Codice Neighbor:');
});

it('mostra e consente di riprovare un errore di rete nel caricamento elenco', async () => {
  vi.mocked(ottieniNeighborsVerificati)
    .mockRejectedValueOnce(new TypeError('rete non disponibile'))
    .mockResolvedValueOnce([neighbor]);
  await renderElenco();

  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    'Errore di rete durante caricare l’elenco.',
  );
  await clicca('Aggiorna elenco');

  expect(container.textContent).toContain('Ada Rossi');
  expect(container.querySelector('[role="alert"]')).toBeNull();
});

it('mostra l’elenco vuoto quando il servizio non restituisce Neighbor verificati', async () => {
  vi.mocked(ottieniNeighborsVerificati).mockResolvedValueOnce([]);
  await renderElenco();

  expect(container.textContent).toContain('Non ci sono Neighbor verificati.');
});
