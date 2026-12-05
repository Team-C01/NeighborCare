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
  default: () => null,
}));

vi.mock('../../../src/sottosistemi/gestione_richieste/pages/NuovaRichiesta.jsx', () => ({
  default: () => null,
}));

vi.mock('../../../src/sottosistemi/gestione_comunicazione/pages/ChatRichiesta.jsx', () => ({
  default: () => null,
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
