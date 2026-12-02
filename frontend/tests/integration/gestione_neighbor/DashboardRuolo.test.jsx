import { act } from 'react';
import { createRoot } from 'react-dom/client';
import { afterEach, expect, it, vi } from 'vitest';
import DashboardRuolo from '../../../src/components/DashboardRuolo.jsx';

vi.mock('../../../src/components/NavigazioneRuolo.jsx', () => ({
  default: ({ ruolo }) => <nav data-testid="navigazione">{ruolo}</nav>,
}));

vi.mock('../../../src/sottosistemi/gestione_neighbor/pages/ElencoNeighborInAttesa.jsx', () => ({
  default: () => <div data-testid="elenco-neighbor" />,
}));

const identita = {
  nome: 'Ada',
  cognome: 'Rossi',
  ruolo: 'BENEFICIARIO',
};

let container;
let root;

afterEach(async () => {
  if (root) {
    await act(async () => root.unmount());
    root = undefined;
  }
  container?.remove();
  container = undefined;
  globalThis.IS_REACT_ACT_ENVIRONMENT = false;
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
