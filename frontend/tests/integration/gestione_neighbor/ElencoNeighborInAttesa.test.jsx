import { act } from 'react';
import { createRoot } from 'react-dom/client';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import ElencoNeighborInAttesa from '../../../src/sottosistemi/gestione_neighbor/pages/ElencoNeighborInAttesa.jsx';
import {
  attivaNeighbor,
  ottieniNeighborsInAttesa,
  ottieniProfiloNeighbor,
  rifiutaNeighbor,
} from '../../../src/sottosistemi/gestione_neighbor/services/neighborService.js';

vi.mock('../../../src/sottosistemi/gestione_neighbor/services/neighborService.js', () => ({
  attivaNeighbor: vi.fn(),
  ottieniNeighborsInAttesa: vi.fn(),
  ottieniProfiloNeighbor: vi.fn(),
  rifiutaNeighbor: vi.fn(),
}));

const neighbor = {
  codiceNeighbor: 'NB0012',
  nome: 'Ada',
  cognome: 'Rossi',
};

const profilo = {
  ...neighbor,
  dataNascita: '1990-01-02',
  indirizzo: 'Via di prova 1',
  email: 'ada.rossi@example.test',
  tipoDocumento: 'Carta di identità',
  codiceDocumento: 'DOC-SINTETICO-12',
};

let container;
let root;

beforeEach(() => {
  globalThis.IS_REACT_ACT_ENVIRONMENT = true;
  container = document.createElement('div');
  document.body.append(container);
  root = createRoot(container);
  vi.mocked(ottieniNeighborsInAttesa).mockResolvedValue([neighbor]);
  vi.mocked(ottieniProfiloNeighbor).mockResolvedValue(profilo);
  vi.mocked(attivaNeighbor).mockResolvedValue(undefined);
  vi.mocked(rifiutaNeighbor).mockResolvedValue(undefined);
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
  await act(async () => root.render(<ElencoNeighborInAttesa />));
}

async function clicca(testo) {
  const pulsante = [...container.querySelectorAll('button')].find(
    (elemento) => elemento.textContent.trim() === testo,
  );
  expect(pulsante).toBeDefined();
  await act(async () => pulsante.click());
}

it('TC_C_02.1 non avvia la verifica se nessun profilo è selezionato', async () => {
  await renderElenco();

  expect(container.textContent).toContain(
    'Seleziona un Neighbor per visualizzarne il profilo.',
  );
  expect(container.textContent).not.toContain('Verifica Neighbor');
  expect(attivaNeighbor).not.toHaveBeenCalled();
  expect(rifiutaNeighbor).not.toHaveBeenCalled();
});

it('TC_C_02.2 mostra l’errore e conserva il candidato se non è più in attesa', async () => {
  vi.mocked(attivaNeighbor).mockRejectedValue(
    Object.assign(new Error('stato non valido'), { status: 409 }),
  );
  await renderElenco();
  await clicca('Ada Rossi');
  await clicca('Verifica Neighbor');
  await clicca('Conferma verifica');

  expect(attivaNeighbor).toHaveBeenCalledWith('NB0012');
  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    'Il Neighbor non è più in attesa.',
  );
  expect(container.textContent).toContain('Ada Rossi');
  expect(container.textContent).not.toContain(
    'Account del Neighbor attivato e impostato su Verificato con successo',
  );
});

it('TC_C_02.3 verifica il candidato, lo rimuove e mostra conferma', async () => {
  await renderElenco();
  await clicca('Ada Rossi');
  await clicca('Verifica Neighbor');
  await clicca('Conferma verifica');

  expect(attivaNeighbor).toHaveBeenCalledWith('NB0012');
  expect(container.textContent).not.toContain('Ada Rossi');
  expect(container.querySelector('[role="status"]')?.textContent).toContain(
    'Account del Neighbor attivato e impostato su Verificato con successo',
  );
});

it('rifiuta il candidato senza richiedere una motivazione e lo rimuove dopo il successo', async () => {
  await renderElenco();
  await clicca('Ada Rossi');
  await clicca('Rifiuta Neighbor');

  expect(container.textContent).toContain(
    'Confermi il rifiuto della registrazione di questo Neighbor?',
  );
  expect(container.querySelector('textarea')).toBeNull();
  await clicca('Conferma rifiuto');

  expect(rifiutaNeighbor).toHaveBeenCalledWith('NB0012');
  expect(container.textContent).not.toContain('Ada Rossi');
  expect(container.querySelector('[role="status"]')?.textContent).toContain(
    'Rifiuto registrato.',
  );
});

it('mostra un errore se il caricamento dei dettagli fallisce', async () => {
  vi.mocked(ottieniProfiloNeighbor).mockRejectedValueOnce(
    new Error('dettagli non disponibili'),
  );
  await renderElenco();
  await clicca('Ada Rossi');

  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    'Impossibile caricare i dettagli.',
  );
  expect(attivaNeighbor).not.toHaveBeenCalled();
  expect(rifiutaNeighbor).not.toHaveBeenCalled();
});

it('conserva il candidato e segnala il fallimento dell’aggiornamento', async () => {
  vi.mocked(attivaNeighbor).mockRejectedValueOnce(
    new Error('aggiornamento non riuscito'),
  );
  await renderElenco();
  await clicca('Ada Rossi');
  await clicca('Verifica Neighbor');
  await clicca('Conferma verifica');

  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    'Impossibile aggiornare lo stato del Neighbor.',
  );
  expect(container.textContent).toContain('Ada Rossi');
  expect(container.textContent).not.toContain(
    'Account del Neighbor attivato e impostato su Verificato con successo',
  );
});

it('conserva il candidato e segnala il fallimento del rifiuto', async () => {
  vi.mocked(rifiutaNeighbor).mockRejectedValueOnce(
    new Error('rifiuto non riuscito'),
  );
  await renderElenco();
  await clicca('Ada Rossi');
  await clicca('Rifiuta Neighbor');
  await clicca('Conferma rifiuto');

  expect(rifiutaNeighbor).toHaveBeenCalledWith('NB0012');
  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    'Impossibile aggiornare lo stato del Neighbor.',
  );
  expect(container.textContent).toContain('Ada Rossi');
  expect(container.textContent).not.toContain('Rifiuto registrato.');
});

it('mostra il caricamento iniziale e l’elenco vuoto dopo la risposta', async () => {
  let completaCaricamento;
  vi.mocked(ottieniNeighborsInAttesa).mockReturnValueOnce(
    new Promise((resolve) => {
      completaCaricamento = resolve;
    }),
  );
  await renderElenco();

  expect(container.querySelector('[role="status"]')?.textContent).toContain(
    'Caricamento dell’elenco',
  );
  expect(container.querySelector('button')?.disabled).toBe(true);

  await act(async () => completaCaricamento([]));
  expect(container.textContent).toContain('Non ci sono Neighbor in attesa di verifica.');
});

it('mostra un errore di rete per il caricamento dell’elenco e consente di riprovare', async () => {
  vi.mocked(ottieniNeighborsInAttesa)
    .mockRejectedValueOnce(new TypeError('rete non disponibile'))
    .mockResolvedValueOnce([neighbor]);
  await renderElenco();

  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    'Errore di rete caricare l’elenco.',
  );
  await clicca('Riprova');
  expect(container.textContent).toContain('Ada Rossi');
  expect(container.querySelector('[role="alert"]')).toBeNull();
});

it('mostra un errore di autorizzazione per il caricamento dell’elenco', async () => {
  vi.mocked(ottieniNeighborsInAttesa).mockRejectedValueOnce(
    Object.assign(new Error('vietato'), { status: 403 }),
  );
  await renderElenco();

  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    'Non sei autorizzato a gestire i Neighbor di questa comunità.',
  );
});

it('mostra il caricamento del profilo mentre recupera i dettagli', async () => {
  let completaProfilo;
  vi.mocked(ottieniProfiloNeighbor).mockReturnValueOnce(
    new Promise((resolve) => {
      completaProfilo = resolve;
    }),
  );
  await renderElenco();
  await clicca('Ada Rossi');

  expect(container.querySelector('[role="status"]')?.textContent).toContain(
    'Caricamento del profilo',
  );
  await act(async () => completaProfilo(profilo));
  expect(container.textContent).toContain('ada.rossi@example.test');
});

it('consente di riprovare il caricamento dei dettagli dopo un errore 404', async () => {
  vi.mocked(ottieniProfiloNeighbor)
    .mockRejectedValueOnce(Object.assign(new Error('non trovato'), { status: 404 }))
    .mockResolvedValueOnce(profilo);
  await renderElenco();
  await clicca('Ada Rossi');

  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    'Il profilo selezionato non è più disponibile tra quelli in attesa.',
  );
  await clicca('Riprova');
  expect(container.textContent).toContain('ada.rossi@example.test');
});

it('segnala l’errore di rete nei dettagli e non mostra azioni premature', async () => {
  vi.mocked(ottieniProfiloNeighbor).mockRejectedValueOnce(
    new TypeError('rete non disponibile'),
  );
  await renderElenco();
  await clicca('Ada Rossi');

  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    'Errore di rete caricare i dettagli.',
  );
  expect(container.textContent).not.toContain('Verifica Neighbor');
});

it('usa i valori sostitutivi quando i dati opzionali del profilo mancano', async () => {
  vi.mocked(ottieniProfiloNeighbor).mockResolvedValueOnce({
    ...profilo,
    dataNascita: null,
    indirizzo: '',
    tipoDocumento: null,
    codiceDocumento: '',
    immagineDocumento: null,
  });
  await renderElenco();
  await clicca('Ada Rossi');

  expect(container.textContent).toContain('Non indicata');
  expect(container.textContent).toContain('Non indicato');
  expect(container.textContent).toContain('Immagine del documento non disponibile.');
  expect(container.querySelector('img')).toBeNull();
});

it.each([
  ['PNG', 'iVBORw0KGgo'],
  ['JPEG', '/9j/'],
  ['GIF', 'R0lGOD'],
  ['WebP', 'UklGR'],
])('mostra l’anteprima del documento %s', async (_formato, prefisso) => {
  vi.mocked(ottieniProfiloNeighbor).mockResolvedValueOnce({
    ...profilo,
    immagineDocumento: `${prefisso}sintetico`,
  });
  await renderElenco();
  await clicca('Ada Rossi');

  expect(container.querySelector('img')?.getAttribute('src')).toMatch(
    /^data:image\/(png|jpeg|gif|webp);base64,/,
  );
});

it('segnala quando il formato dell’immagine del documento non è supportato', async () => {
  vi.mocked(ottieniProfiloNeighbor).mockResolvedValueOnce({
    ...profilo,
    immagineDocumento: 'formato-sintetico',
  });
  await renderElenco();
  await clicca('Ada Rossi');

  expect(container.querySelector('img')).toBeNull();
  expect(container.querySelector('[role="status"]')?.textContent).toContain(
    'Anteprima del documento non disponibile',
  );
});

it('annulla la conferma senza chiamare il servizio', async () => {
  await renderElenco();
  await clicca('Ada Rossi');
  const pulsanteVerifica = container.querySelector('.neighbor-azioni button');
  expect(pulsanteVerifica?.textContent.trim()).toBe('Verifica Neighbor');
  await act(async () => pulsanteVerifica.click());
  await clicca('Annulla');

  expect(container.textContent).toContain('Ada Rossi');
  expect(container.textContent).not.toContain('Confermi la partecipazione');
  expect(attivaNeighbor).not.toHaveBeenCalled();
});

it('ignora una nuova selezione dello stesso candidato', async () => {
  await renderElenco();
  await clicca('Ada Rossi');
  await clicca('Ada Rossi');

  expect(ottieniProfiloNeighbor).toHaveBeenCalledOnce();
  expect(container.textContent).toContain('ada.rossi@example.test');
});

it('rimuove la selezione se un aggiornamento dell’elenco non la include più', async () => {
  await renderElenco();
  await clicca('Ada Rossi');
  vi.mocked(ottieniNeighborsInAttesa).mockResolvedValueOnce([]);
  await clicca('Aggiorna elenco');

  expect(container.textContent).toContain('Non ci sono Neighbor in attesa di verifica.');
  expect(container.textContent).not.toContain('ada.rossi@example.test');
});

it('mantiene la selezione se l’aggiornamento dell’elenco contiene ancora il Neighbor', async () => {
  await renderElenco();
  await clicca('Ada Rossi');
  vi.mocked(ottieniNeighborsInAttesa).mockResolvedValueOnce([neighbor]);
  await clicca('Aggiorna elenco');

  expect(container.textContent).toContain('ada.rossi@example.test');
});

it('ignora i dettagli arrivati in ritardo dopo la selezione di un altro Neighbor', async () => {
  const secondoNeighbor = {
    codiceNeighbor: 'NB0013',
    nome: 'Bruno',
    cognome: 'Bianchi',
  };
  const secondoProfilo = {
    ...secondoNeighbor,
    email: 'bruno.bianchi@example.test',
  };
  let completaPrimoProfilo;
  vi.mocked(ottieniNeighborsInAttesa).mockResolvedValueOnce([neighbor, secondoNeighbor]);
  vi.mocked(ottieniProfiloNeighbor)
    .mockReturnValueOnce(new Promise((resolve) => {
      completaPrimoProfilo = resolve;
    }))
    .mockResolvedValueOnce(secondoProfilo);
  await renderElenco();
  await clicca('Ada Rossi');
  await clicca('Bruno Bianchi');

  expect(container.textContent).toContain('bruno.bianchi@example.test');
  await act(async () => completaPrimoProfilo(profilo));
  expect(container.textContent).toContain('bruno.bianchi@example.test');
  expect(container.textContent).not.toContain('ada.rossi@example.test');
});

it('disabilita la conferma mentre l’aggiornamento dello stato è in corso', async () => {
  let completaVerifica;
  vi.mocked(attivaNeighbor).mockReturnValueOnce(
    new Promise((resolve) => {
      completaVerifica = resolve;
    }),
  );
  await renderElenco();
  await clicca('Ada Rossi');
  await clicca('Verifica Neighbor');
  await clicca('Conferma verifica');

  const conferma = [...container.querySelectorAll('button')].find(
    (elemento) => elemento.textContent.includes('Aggiornamento in corso'),
  );
  expect(conferma?.disabled).toBe(true);

  await act(async () => completaVerifica());
  expect(container.querySelector('[role="status"]')?.textContent).toContain(
    'Account del Neighbor attivato e impostato su Verificato con successo',
  );
});
