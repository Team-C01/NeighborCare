import { afterEach, expect, it, vi } from 'vitest';
import { ottieniNotifiche } from '../../src/sottosistemi/gestione_notifiche/services/notificaService.js';

afterEach(() => {
  vi.unstubAllGlobals();
});

it('ottieniNotifiche recupera le notifiche personali dall’API', async () => {
  const notifiche = [
    {
      idNotifica: 12,
      titolo: 'Richiesta accettata',
      testo: 'La tua richiesta è stata accettata',
      tipoNotifica: 'RICHIESTA_ACCETTATA',
      dataOra: '2026-11-30T12:00:00',
    },
  ];
  const fetchMock = vi.fn().mockResolvedValue({
    ok: true,
    json: async () => notifiche,
  });
  vi.stubGlobal('fetch', fetchMock);

  await expect(ottieniNotifiche()).resolves.toEqual(notifiche);
  expect(fetchMock).toHaveBeenCalledWith('/api/notifiche', expect.any(Object));
});
