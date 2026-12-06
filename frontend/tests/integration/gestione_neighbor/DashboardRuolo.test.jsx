import { act } from 'react';
import { createRoot } from 'react-dom/client';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import DashboardRuolo from '../../../src/components/DashboardRuolo.jsx';
import { ottieniRichiesteAssegnate } from '../../../src/sottosistemi/gestione_richieste/services/richiestaService.js';

const richiestaService = vi.hoisted(() => ({
  ottieniRichiesteMie: vi.fn(),
  ottieniRichiesteAssegnate: vi.fn(),
}));

vi.mock(
  '../../../src/sottosistemi/gestione_richieste/services/richiestaService.js',
  () => richiestaService,
);

vi.mock('../../../src/components/NavigazioneRuolo.jsx', () => ({
  default: ({ ruolo }) => <nav data-testid="navigazione">{ruolo}</nav>,
}));

vi.mock('../../../src/sottosistemi/gestione_richieste/pages/BachecaRichieste.jsx', () => ({
  default: ({ sezione, onTornaDashboard }) => (
    <div data-testid="bacheca-richieste" data-sezione={sezione}>
      <button type="button" onClick={onTornaDashboard}>Torna alla dashboard</button>
    </div>
  ),
  ContenutoRiepilogoRichiesta: ({ richiesta }) => (
    <p data-testid="riepilogo-richiesta">{richiesta.tipologiaCommissione}</p>
  ),
}));

vi.mock('../../../src/sottosistemi/gestione_richieste/pages/NuovaRichiesta.jsx', () => ({
  default: ({ modalitaIniziale, onAnnulla, onCreata }) => (
    <div data-testid="nuova-richiesta" data-modalita={modalitaIniziale}>
      <button type="button" onClick={onAnnulla}>Annulla modulo</button>
      <button
        type="button"
        onClick={() => onCreata({
          codiceRichiesta: 'REQ-NUOVA',
          stato: 'IN_ATTESA',
        })}
      >
        Simula creazione
      </button>
    </div>
  ),
}));

vi.mock('../../../src/sottosistemi/gestione_comunicazione/pages/ChatRichiesta.jsx', () => ({
  default: ({ bozzaIniziale, onBozzaChange, onChiudi }) => (
    <div data-testid="chat-richiesta">
      <output>{bozzaIniziale}</output>
      <button type="button" onClick={() => onBozzaChange('bozza salvata')}>Aggiorna bozza</button>
      <button type="button" onClick={onChiudi}>Chiudi chat</button>
    </div>
  ),
}));

vi.mock('../../../src/sottosistemi/gestione_neighbor/pages/ElencoNeighborInAttesa.jsx', () => ({
  default: () => <div data-testid="elenco-neighbor" />,
}));

vi.mock('../../../src/sottosistemi/gestione_neighbor/pages/ElencoNeighborVerificati.jsx', () => ({
  default: () => null,
}));

const identita = {
  nome: 'Ada',
  cognome: 'Rossi',
  ruolo: 'BENEFICIARIO',
};

let container;
let root;

beforeEach(() => {
  vi.clearAllMocks();
  richiestaService.ottieniRichiesteMie.mockResolvedValue([]);
  richiestaService.ottieniRichiesteAssegnate.mockResolvedValue([]);
});

afterEach(async () => {
  if (root) {
    await act(async () => root.unmount());
    root = undefined;
  }
  container?.remove();
  container = undefined;
  globalThis.IS_REACT_ACT_ENVIRONMENT = false;
  vi.useRealTimers();
  vi.clearAllMocks();
});

async function renderDashboard(props = {}) {
  globalThis.IS_REACT_ACT_ENVIRONMENT = true;
  container = document.createElement('div');
  document.body.append(container);
  root = createRoot(container);

  await act(async () => {
    root.render(
      <DashboardRuolo
        identita={{ ...identita, ...props.identita }}
        onLogout={props.onLogout ?? vi.fn()}
        logoutInCorso={props.logoutInCorso ?? false}
        errore={props.errore}
      />,
    );
  });
}

function elementiConTestoEsatto(testo) {
  return [...container.querySelectorAll('*')].filter(
    (elemento) => elemento.children.length === 0
      && elemento.textContent.trim() === String(testo),
  );
}

async function cliccaPulsante(testo) {
  const pulsante = [...container.querySelectorAll('button')]
    .find((elemento) => `${elemento.textContent} ${elemento.getAttribute('aria-label') || ''}`
      .toLocaleLowerCase()
      .includes(testo.toLocaleLowerCase()));
  expect(pulsante).toBeDefined();
  await act(async () => pulsante.click());
}

function richiesteBeneficiario() {
  return [
    {
      idRichiesta: null,
      codiceRichiesta: 'REQ-ATTESA',
      stato: 'IN_ATTESA',
      tipologiaCommissione: 'Ritiro spesa',
      dataRitiro: '23/05/2027',
      fasciaOrariaRitiro: '10:00 - 11:00',
    },
    {
      idRichiesta: 22,
      codiceRichiesta: 'REQ-ACCETTATA',
      stato: 'ACCETTATA',
      tipologiaCommissione: 'Ritiro farmaci',
      nomeNeighbor: 'Luca',
      cognomeNeighbor: 'Bianchi',
    },
    {
      idRichiesta: 23,
      codiceRichiesta: 'REQ-COMPLETATA',
      stato: 'COMPLETATA',
      dataConsegna: '24/05/2027',
    },
    {
      idRichiesta: 24,
      codiceRichiesta: 'REQ-ANNULLATA',
      stato: 'ANNULLATA',
    },
  ];
}

it.each([
  ['BENEFICIARIO', 'Beneficiario'],
  ['NEIGHBOR', 'Neighbor'],
])('mostra la dashboard %s senza la sezione di verifica Neighbor', async (ruolo, etichetta) => {
  await renderDashboard({ identita: { ruolo } });

  expect(container.querySelector('.ruolo-utente')?.textContent).toBe(etichetta);
  expect(container.querySelector('[data-testid="navigazione"]')?.textContent).toBe(etichetta);
  expect(container.querySelector('[data-testid="elenco-neighbor"]')).toBeNull();
});

it('mostra l’elenco di verifica nella dashboard del Coordinatore', async () => {
  await renderDashboard({ identita: { ruolo: 'COORDINATORE' } });

  expect(container.querySelector('[data-testid="elenco-neighbor"]')).not.toBeNull();
  expect(container.querySelector('[data-testid="navigazione"]')?.textContent).toBe('Coordinatore');
});

it('mostra gli errori e disabilita il logout mentre è in corso', async () => {
  await renderDashboard({
    errore: 'Sessione non disponibile',
    logoutInCorso: true,
  });

  expect(container.querySelector('[role="alert"]')?.textContent).toBe(
    'Sessione non disponibile',
  );
  expect(container.querySelector('button')?.disabled).toBe(true);
  expect(container.querySelector('button')?.textContent).toContain('Uscita in corso');
});

it('inoltra il click di uscita al gestore', async () => {
  const onLogout = vi.fn();
  await renderDashboard({ onLogout });

  await act(async () => container.querySelector('button').click());
  expect(onLogout).toHaveBeenCalledOnce();
});

it('[CP_UC_C_02 CC1] conta come attive solo ACCETTATA e RITIRATA', async () => {
  richiestaService.ottieniRichiesteAssegnate.mockResolvedValueOnce([
    { stato: 'ACCETTATA' },
    { stato: 'RITIRATA' },
    { stato: 'IN_ATTESA' },
  ]);
  await renderDashboard({ identita: { ruolo: 'NEIGHBOR' } });

  expect(ottieniRichiesteAssegnate).toHaveBeenCalledOnce();
  expect(elementiConTestoEsatto(2).length).toBeGreaterThan(0);
});

it('[CP_UC_C_02 CC2] mostra zero quando non ci sono richieste assegnate', async () => {
  richiestaService.ottieniRichiesteAssegnate.mockResolvedValueOnce([]);
  await renderDashboard({ identita: { ruolo: 'NEIGHBOR' } });

  expect(ottieniRichiesteAssegnate).toHaveBeenCalledOnce();
  expect(elementiConTestoEsatto(0).length).toBeGreaterThan(0);
  expect(container.querySelector('[role="alert"]')).toBeNull();
});

it('non mostra zero mentre il conteggio delle richieste assegnate è in caricamento', async () => {
  let completaCaricamento;
  richiestaService.ottieniRichiesteAssegnate.mockReturnValueOnce(
    new Promise((resolve) => {
      completaCaricamento = resolve;
    }),
  );
  await renderDashboard({ identita: { ruolo: 'NEIGHBOR' } });

  expect(elementiConTestoEsatto(0)).toHaveLength(0);

  await act(async () => completaCaricamento([]));
  expect(elementiConTestoEsatto(0).length).toBeGreaterThan(0);
  expect(container.querySelector('[role="alert"]')).toBeNull();
});

it('mostra un feedback accessibile se il conteggio delle richieste assegnate fallisce', async () => {
  richiestaService.ottieniRichiesteAssegnate.mockRejectedValueOnce(
    new Error('Errore di rete'),
  );
  await renderDashboard({ identita: { ruolo: 'NEIGHBOR' } });

  const feedback = container.querySelector('[role="alert"]');
  expect(feedback).not.toBeNull();
  expect(feedback.textContent.trim()).not.toBe('');
  expect(elementiConTestoEsatto(0)).toHaveLength(0);
});

it('mostra in alto l’errore del conteggio Neighbor e lo rimuove dopo 5 secondi', async () => {
  vi.useFakeTimers();
  richiestaService.ottieniRichiesteAssegnate.mockRejectedValueOnce(
    new Error('Errore di rete'),
  );
  await renderDashboard({ identita: { ruolo: 'NEIGHBOR' } });

  const feedback = container.querySelector('[role="alert"]');
  const contenutoDashboard = container.querySelector('.neighbor-benvenuto');
  expect(feedback).not.toBeNull();
  expect(contenutoDashboard).not.toBeNull();
  expect(
    feedback.compareDocumentPosition(contenutoDashboard)
      & Node.DOCUMENT_POSITION_FOLLOWING,
  ).toBeTruthy();

  await act(async () => {
    await vi.advanceTimersByTimeAsync(4999);
  });
  expect(container.querySelector('[role="alert"]')).toBe(feedback);

  await act(async () => {
    await vi.advanceTimersByTimeAsync(1);
  });
  expect(container.querySelector('[role="alert"]')).toBeNull();
});

it('consente al beneficiario di consultare richieste, dettagli, chat e storico', async () => {
  richiestaService.ottieniRichiesteMie.mockResolvedValueOnce(richiesteBeneficiario());
  await renderDashboard();

  await cliccaPulsante('Le mie richieste');
  expect(container.querySelector('#titolo-richieste')?.textContent).toBe('Le mie richieste');
  expect(container.textContent).toContain('In attesa');
  expect(container.textContent).toContain('Ritiro spesa');
  expect(container.textContent).toContain('23/05/2027, 10:00 - 11:00');
  expect(container.textContent).toContain('Neighbor: Luca Bianchi');

  await cliccaPulsante('Vedi dettagli');
  expect(container.querySelector('#titolo-dettaglio-beneficiario')).not.toBeNull();
  expect(container.querySelector('[data-testid="riepilogo-richiesta"]')?.textContent)
    .toBe('Ritiro spesa');
  expect(container.querySelector('button[aria-label^="Torna all"]')).not.toBeNull();
  await cliccaPulsante('Indietro');

  expect(container.textContent).toContain('In corso');
  await cliccaPulsante('Vedi dettagli e Chat');
  await cliccaPulsante('Apri chat');
  expect(container.querySelector('[data-testid="chat-richiesta"]')).not.toBeNull();
  await cliccaPulsante('Aggiorna bozza');
  await cliccaPulsante('Chiudi chat');
  await cliccaPulsante('Vedi dettagli e Chat');
  await cliccaPulsante('Apri chat');
  expect(container.querySelector('output')?.textContent).toBe('bozza salvata');

  await cliccaPulsante('Chiudi chat');
  await cliccaPulsante('Torna alla Dashboard');
  await cliccaPulsante('Storico');
  expect(container.querySelector('#titolo-richieste')?.textContent).toBe('Storico');
  expect(container.textContent).toContain('Completata');
  expect(container.textContent).toContain('24/05/2027');
  expect(container.textContent).toContain('Annullata');
  expect(container.textContent).toContain('REQ-ANNULLATA');
});

it('apre i moduli manuale e vocale e mostra la conferma di creazione', async () => {
  await renderDashboard();
  await cliccaPulsante('Chiedi a voce');
  expect(container.querySelector('[data-testid="nuova-richiesta"]')?.dataset.modalita)
    .toBe('voce');

  await cliccaPulsante('Annulla modulo');
  await cliccaPulsante('Nuova richiesta');
  expect(container.querySelector('[data-testid="nuova-richiesta"]')?.dataset.modalita)
    .toBe('manuale');

  await cliccaPulsante('Simula creazione');
  expect(container.querySelector('[role="status"]')?.textContent)
    .toBe('Richiesta creata con successo.');
  await cliccaPulsante('Le mie richieste');
  expect(container.textContent).toContain('REQ-NUOVA');
});

it('mostra gli stati vuoti delle richieste attive e dello storico', async () => {
  richiestaService.ottieniRichiesteMie.mockResolvedValueOnce([]);
  await renderDashboard();

  await cliccaPulsante('Le mie richieste');
  expect(container.textContent).toContain('Non hai ancora richieste attive.');
  await cliccaPulsante('Torna alla Dashboard');
  await cliccaPulsante('Storico');
  expect(container.textContent).toContain('Non hai richieste nello storico.');
});

it.each([
  [Object.assign(new Error('session'), { status: 401 }), 'Sessione non disponibile'],
  [Object.assign(new Error('forbidden'), { status: 403 }), 'Non sei autorizzato a consultare le richieste.'],
  [new TypeError('network'), 'Errore di rete durante il caricamento delle richieste.'],
  [new Error('unexpected'), 'Non è stato possibile caricare le richieste.'],
])('mostra il feedback corretto se il caricamento delle richieste fallisce', async (errore, messaggio) => {
  richiestaService.ottieniRichiesteMie.mockRejectedValueOnce(errore);
  await renderDashboard();

  expect(container.querySelector('[role="alert"]')?.textContent).toBe(messaggio);
});

it('apre le due sezioni Neighbor e consente di tornare alla dashboard', async () => {
  await renderDashboard({ identita: { ruolo: 'NEIGHBOR' } });

  await cliccaPulsante('Bacheca Richieste');
  expect(container.querySelector('[data-testid="bacheca-richieste"]')?.dataset.sezione)
    .toBe('disponibili');
  await cliccaPulsante('Torna alla dashboard');
  await cliccaPulsante('Richieste Attive');
  expect(container.querySelector('[data-testid="bacheca-richieste"]')?.dataset.sezione)
    .toBe('assegnate');
  await cliccaPulsante('Torna alla dashboard');
  expect(container.querySelector('.neighbor-dashboard-home')).not.toBeNull();
});
