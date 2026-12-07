import { act } from 'react';
import { createRoot } from 'react-dom/client';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import BachecaRichieste from '../../../src/sottosistemi/gestione_richieste/pages/BachecaRichieste.jsx';

const richiestaService = vi.hoisted(() => ({
  accettaRichiesta: vi.fn(),
  ottieniDettagliCompleti: vi.fn(),
  ottieniDettagliParziali: vi.fn(),
  ottieniRichiesteAssegnate: vi.fn(),
  ottieniRichiesteDisponibili: vi.fn(),
}));

vi.mock(
  '../../../src/sottosistemi/gestione_richieste/services/richiestaService.js',
  () => richiestaService,
);

const richiestaDisponibile = {
  idRichiesta: 12,
  codiceRichiesta: 'REQ-04122026-0012',
  tipologiaCommissione: 'Ritiro spesa',
};

const richiestaAssegnata = {
  idRichiesta: richiestaDisponibile.idRichiesta,
  codiceRichiesta: richiestaDisponibile.codiceRichiesta,
  stato: 'ACCETTATA',
};

const dettagliParziali = {
  codiceRichiesta: richiestaDisponibile.codiceRichiesta,
  luogoRitiro: 'Via Roma, Salerno',
  luogoConsegna: 'Via Verdi, Salerno',
  inizioFasciaConsegna: '2026-12-05T10:00:00',
  fineFasciaConsegna: '2026-12-05T12:00:00',
};

const dettagliCompleti = {
  ...dettagliParziali,
  tipologiaCommissione: 'Ritiro spesa',
  descrizione: 'Ritiro di una spesa già preparata',
  luogoRitiro: 'Via Roma 123, Salerno',
  luogoConsegna: 'Via Verdi 456, Salerno',
  nomeBeneficiario: 'Ada',
  cognomeBeneficiario: 'Rossi',
};

let container;
let root;
let geolocationDescriptor;
let getCurrentPosition;

async function renderBacheca(props = {}) {
  globalThis.IS_REACT_ACT_ENVIRONMENT = true;
  container = document.createElement('div');
  document.body.append(container);
  root = createRoot(container);

  await act(async () => root.render(<BachecaRichieste {...props} />));
  return container;
}

async function clicca(pulsante) {
  await act(async () => {
    pulsante.click();
    await Promise.resolve();
    await Promise.resolve();
  });
}

async function abilitaPosizione(app = container) {
  await clicca(
    [...app.querySelectorAll('button')].find(
      (pulsante) => pulsante.textContent.trim() === 'Attiva geolocalizzazione',
    ),
  );
  await act(async () => {
    await Promise.resolve();
  });
}

async function apriDettagli(app = container) {
  await clicca(
    [...app.querySelectorAll('button')].find(
      (pulsante) => pulsante.textContent.trim() === 'Visualizza dettagli',
    ),
  );
}

beforeEach(() => {
  vi.clearAllMocks();
  richiestaService.ottieniRichiesteDisponibili.mockResolvedValue([
    richiestaDisponibile,
  ]);
  richiestaService.ottieniRichiesteAssegnate.mockResolvedValue([]);
  richiestaService.ottieniDettagliParziali.mockResolvedValue(dettagliParziali);
  richiestaService.ottieniDettagliCompleti.mockResolvedValue(dettagliCompleti);
  richiestaService.accettaRichiesta.mockResolvedValue(dettagliCompleti);

  geolocationDescriptor = Object.getOwnPropertyDescriptor(
    navigator,
    'geolocation',
  );
  getCurrentPosition = vi.fn((successo) => {
    successo({ coords: { latitude: 40.7, longitude: 14.8 } });
  });
  Object.defineProperty(navigator, 'geolocation', {
    configurable: true,
    value: { getCurrentPosition },
  });
});

afterEach(async () => {
  if (root) {
    await act(async () => root.unmount());
    root = undefined;
  }
  container?.remove();
  container = undefined;
  if (geolocationDescriptor) {
    Object.defineProperty(navigator, 'geolocation', geolocationDescriptor);
  } else {
    delete navigator.geolocation;
  }
  globalThis.IS_REACT_ACT_ENVIRONMENT = false;
});

it('TC_NB_06.3: non apre la bacheca se la geolocalizzazione è negata', async () => {
  getCurrentPosition.mockImplementation((_successo, errore) => {
    errore({ code: 1 });
  });

  const app = await renderBacheca();
  await abilitaPosizione(app);

  expect(app.querySelector('[role="alert"]')?.textContent).toContain(
    'Autorizzazione alla geolocalizzazione negata. Consenti l’accesso alla posizione e riprova.',
  );
  expect(richiestaService.ottieniRichiesteDisponibili).not.toHaveBeenCalled();
});

it('non apre la bacheca se il browser non espone la geolocalizzazione', async () => {
  Object.defineProperty(navigator, 'geolocation', {
    configurable: true,
    value: undefined,
  });

  const app = await renderBacheca();
  await abilitaPosizione(app);

  expect(app.querySelector('[role="alert"]')?.textContent.trim()).not.toBe('');
  expect(richiestaService.ottieniRichiesteDisponibili).not.toHaveBeenCalled();
});

it('mostra un feedback accessibile se il caricamento della bacheca fallisce', async () => {
  richiestaService.ottieniRichiesteDisponibili.mockRejectedValue(
    new TypeError('Connessione non disponibile'),
  );

  const app = await renderBacheca();
  await abilitaPosizione(app);

  expect(app.querySelector('[role="alert"]')?.textContent.trim()).not.toBe('');
  expect(richiestaService.ottieniDettagliParziali).not.toHaveBeenCalled();
});

it('TC_NB_06.5: non consente dettagli o accettazione senza una richiesta selezionata', async () => {
  richiestaService.ottieniRichiesteDisponibili.mockResolvedValue([]);

  const app = await renderBacheca();
  await abilitaPosizione(app);

  expect(richiestaService.ottieniRichiesteDisponibili).toHaveBeenCalledOnce();
  expect(
    [...app.querySelectorAll('button')].some((pulsante) =>
      ['Visualizza dettagli', 'Accetta richiesta'].includes(
        pulsante.textContent.trim(),
      ),
    ),
  ).toBe(false);
  expect(richiestaService.ottieniDettagliParziali).not.toHaveBeenCalled();
  expect(richiestaService.accettaRichiesta).not.toHaveBeenCalled();
});

it('TC_NB_06.4: mostra dettagli parziali senza dati personali o civici', async () => {
  const app = await renderBacheca();
  await abilitaPosizione(app);
  await apriDettagli(app);

  expect(richiestaService.ottieniRichiesteDisponibili).toHaveBeenCalledOnce();
  expect(richiestaService.ottieniRichiesteDisponibili).toHaveBeenCalledWith();
  expect(getCurrentPosition).toHaveBeenCalledOnce();
  expect(richiestaService.ottieniDettagliParziali).toHaveBeenCalledWith(12);
  expect(app.textContent).toContain('Dettagli parziali');
  expect(app.textContent).toContain('Via Roma, Salerno');
  expect(app.textContent).toContain('Via Verdi, Salerno');
  expect(app.textContent).not.toContain('Ada');
  expect(app.textContent).not.toContain('Rossi');
  expect(app.textContent).not.toContain('123');
  expect(app.textContent).not.toContain('456');
  expect(richiestaService.accettaRichiesta).not.toHaveBeenCalled();
});

it('annulla la presa in carico senza inviare una richiesta di accettazione', async () => {
  const app = await renderBacheca();
  await abilitaPosizione(app);
  await apriDettagli(app);
  await clicca(
    [...app.querySelectorAll('button')].find(
      (pulsante) => pulsante.textContent.trim() === 'Annulla',
    ),
  );

  expect(app.querySelector('[aria-label="Richieste in attesa"]')).not.toBeNull();
  expect(richiestaService.accettaRichiesta).not.toHaveBeenCalled();
});

it('TC_NB_06.6: torna alla bacheca se la richiesta non è più disponibile', async () => {
  richiestaService.accettaRichiesta.mockRejectedValue(
    Object.assign(new Error('Richiesta non disponibile'), { status: 409 }),
  );

  const app = await renderBacheca();
  await abilitaPosizione(app);
  await apriDettagli(app);
  await clicca(
    [...app.querySelectorAll('button')].find(
      (pulsante) => pulsante.textContent.trim() === 'Accetta richiesta',
    ),
  );

  expect(
    [...app.querySelectorAll('[role="status"]')].some((messaggio) =>
      messaggio.textContent.includes('La richiesta non è più disponibile'),
    ),
  ).toBe(true);
  expect(app.querySelector('[aria-label="Richieste in attesa"]')).not.toBeNull();
  expect(app.textContent).not.toContain('Via Verdi 456, Salerno');
});

it('mostra il rifiuto di autorizzazione durante l’accettazione', async () => {
  richiestaService.accettaRichiesta.mockRejectedValue(
    Object.assign(new Error('Accesso negato'), { status: 403 }),
  );

  const app = await renderBacheca();
  await abilitaPosizione(app);
  await apriDettagli(app);
  await clicca(
    [...app.querySelectorAll('button')].find(
      (pulsante) => pulsante.textContent.trim() === 'Accetta richiesta',
    ),
  );

  expect(app.querySelector('[role="alert"]')?.textContent).toContain(
    'il tuo account Neighbor deve essere verificato',
  );
  expect(app.textContent).not.toContain('Hai accettato la richiesta');
});

it('mantiene i dettagli parziali dopo un errore di rete e consente un nuovo tentativo', async () => {
  richiestaService.accettaRichiesta
    .mockRejectedValueOnce(new TypeError('Connessione non disponibile'))
    .mockResolvedValueOnce(dettagliCompleti);

  const app = await renderBacheca();
  await abilitaPosizione(app);
  await apriDettagli(app);
  await clicca(
    [...app.querySelectorAll('button')].find(
      (pulsante) => pulsante.textContent.trim() === 'Accetta richiesta',
    ),
  );

  expect(app.querySelector('[role="alert"]')?.textContent).toContain(
    'Nuovo tentativo',
  );
  expect(app.textContent).toContain('Dettagli parziali');
  expect(app.textContent).not.toContain('Hai accettato la richiesta');

  await clicca(
    [...app.querySelectorAll('button')].find(
      (pulsante) => pulsante.textContent.trim() === 'Nuovo tentativo',
    ),
  );

  expect(richiestaService.accettaRichiesta).toHaveBeenCalledTimes(2);
  expect(app.textContent).toContain('Hai accettato la richiesta');
  expect(app.textContent).toContain('Via Verdi 456, Salerno');
  expect(app.textContent).toContain('Ada Rossi');
});

it('se il caricamento dei dettagli assegnati fallisce, mostra un avviso e consente di riprovare', async () => {
  richiestaService.ottieniRichiesteAssegnate.mockResolvedValueOnce([
    richiestaAssegnata,
  ]);
  richiestaService.ottieniDettagliCompleti
    .mockRejectedValueOnce(new TypeError('Connessione non disponibile'))
    .mockResolvedValueOnce(dettagliCompleti);

  const app = await renderBacheca({ sezione: 'assegnate' });

  expect(richiestaService.ottieniDettagliCompleti).toHaveBeenCalledWith(12);
  expect(app.querySelector('[aria-label="Richieste assegnate"]')).not.toBeNull();
  expect(app.textContent).toContain('Riprova con «Apri dettagli completi».');

  await clicca(
    [...app.querySelectorAll('button')].find(
      (pulsante) => pulsante.textContent.trim() === 'Apri dettagli completi',
    ),
  );

  expect(richiestaService.ottieniDettagliCompleti).toHaveBeenCalledTimes(2);
  expect(app.textContent).toContain('Via Verdi 456, Salerno');
  expect(app.textContent).toContain('Ada Rossi');
});

it('mantiene visibile la bacheca se fallisce anche il nuovo tentativo di caricare i dettagli assegnati', async () => {
  richiestaService.ottieniRichiesteAssegnate.mockResolvedValueOnce([
    richiestaAssegnata,
  ]);
  richiestaService.ottieniDettagliCompleti
    .mockRejectedValueOnce(new TypeError('Connessione non disponibile'))
    .mockRejectedValueOnce(new TypeError('Connessione non disponibile'));

  const app = await renderBacheca({ sezione: 'assegnate' });
  await clicca(
    [...app.querySelectorAll('button')].find(
      (pulsante) => pulsante.textContent.trim() === 'Apri dettagli completi',
    ),
  );

  expect(richiestaService.ottieniDettagliCompleti).toHaveBeenCalledTimes(2);
  expect(app.querySelector('[aria-label="Richieste assegnate"]')).not.toBeNull();
  expect(app.textContent).toContain('Riprova con «Apri dettagli completi».');
});

it('TC_NB_06.7: mostra i dettagli completi dopo una presa in carico riuscita', async () => {
  const app = await renderBacheca();
  await abilitaPosizione(app);
  await apriDettagli(app);
  await clicca(
    [...app.querySelectorAll('button')].find(
      (pulsante) => pulsante.textContent.trim() === 'Accetta richiesta',
    ),
  );

  expect(richiestaService.accettaRichiesta).toHaveBeenCalledWith(12);
  expect(app.textContent).toContain('Hai accettato la richiesta');
  expect(app.textContent).toContain('Ritiro di una spesa già preparata');
  expect(app.textContent).toContain('Via Roma 123, Salerno');
  expect(app.textContent).toContain('Via Verdi 456, Salerno');
  expect(app.textContent).toContain('Ada Rossi');
});
