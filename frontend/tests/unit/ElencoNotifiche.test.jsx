import { act } from 'react';
import { createRoot } from 'react-dom/client';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import ElencoNotifiche from '../../src/sottosistemi/gestione_notifiche/components/ElencoNotifiche.jsx';
import { ottieniNotifiche } from '../../src/sottosistemi/gestione_notifiche/services/notificaService.js';

vi.mock('../../src/sottosistemi/gestione_notifiche/services/notificaService.js', () => ({
  ottieniNotifiche: vi.fn(),
}));

let container;
let root;

beforeEach(() => {
  globalThis.IS_REACT_ACT_ENVIRONMENT = true;
  container = document.createElement('div');
  document.body.append(container);
  root = createRoot(container);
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

it('mostra le notifiche ottenute per il destinatario', async () => {
  vi.mocked(ottieniNotifiche).mockResolvedValue([
    {
      idNotifica: 12,
      titolo: 'Richiesta accettata',
      testo: 'La tua richiesta è stata accettata',
      tipoNotifica: 'RICHIESTA_ACCETTATA',
      dataOra: '2026-11-30T12:00:00',
    },
  ]);

  await act(async () => {
    root.render(<ElencoNotifiche />);
  });

  expect(container.textContent).toContain('Richiesta accettata');
  expect(container.textContent).toContain('La tua richiesta è stata accettata');
});
