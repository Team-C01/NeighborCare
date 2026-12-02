import { afterEach, expect, it, vi } from 'vitest';
import { inviaRichiestaApi } from '../../../src/services/apiClient.js';
import {
  attivaNeighbor,
  ottieniNeighborsInAttesa,
  ottieniProfiloNeighbor,
  rifiutaNeighbor,
} from '../../../src/sottosistemi/gestione_neighbor/services/neighborService.js';

vi.mock('../../../src/services/apiClient.js', () => ({
  inviaRichiestaApi: vi.fn(),
}));

afterEach(() => {
  vi.clearAllMocks();
});

it('recupera l’elenco dei Neighbor in attesa', async () => {
  vi.mocked(inviaRichiestaApi).mockResolvedValueOnce([]);

  await expect(ottieniNeighborsInAttesa()).resolves.toEqual([]);
  expect(inviaRichiestaApi).toHaveBeenCalledWith('/coordinatore/neighbors/in-attesa');
});

it('codifica il codice Neighbor nel percorso del profilo', async () => {
  const profilo = { codiceNeighbor: 'NB 12/à' };
  vi.mocked(inviaRichiestaApi).mockResolvedValueOnce(profilo);

  await expect(ottieniProfiloNeighbor('NB 12/à')).resolves.toBe(profilo);
  expect(inviaRichiestaApi).toHaveBeenCalledWith(
    '/coordinatore/neighbors/NB%2012%2F%C3%A0',
  );
});

it('richiede la verifica con POST', async () => {
  vi.mocked(inviaRichiestaApi).mockResolvedValueOnce(undefined);

  await expect(attivaNeighbor('NB0012')).resolves.toBeUndefined();
  expect(inviaRichiestaApi).toHaveBeenCalledWith(
    '/coordinatore/neighbors/NB0012/verifica',
    { method: 'POST' },
  );
});

it('richiede il rifiuto con POST', async () => {
  vi.mocked(inviaRichiestaApi).mockResolvedValueOnce(undefined);

  await expect(rifiutaNeighbor('NB0012')).resolves.toBeUndefined();
  expect(inviaRichiestaApi).toHaveBeenCalledWith(
    '/coordinatore/neighbors/NB0012/rifiuta',
    { method: 'POST' },
  );
});
