import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import { inviaRichiestaApi } from '../../src/services/apiClient.js';

beforeEach(() => {
  document.cookie = 'XSRF-TOKEN=token-csrf-sintetico; path=/';
});

afterEach(() => {
  vi.unstubAllGlobals();
  document.cookie = 'XSRF-TOKEN=; Max-Age=0; path=/';
});

it('invia FormData senza impostare manualmente il Content-Type multipart', async () => {
  const audio = new Blob(['audio sintetico'], { type: 'audio/webm' });
  const body = new FormData();
  body.append('audio', audio);
  body.append('durataSecondi', '18');
  const fetchMock = vi.fn().mockResolvedValue({
    ok: true,
    status: 200,
    json: async () => ({ tipologiaCommissione: 'Ritiro spesa' }),
  });
  vi.stubGlobal('fetch', fetchMock);

  await inviaRichiestaApi('/richieste/ia', { method: 'POST', body });

  expect(fetchMock).toHaveBeenCalledOnce();
  const [url, opzioni] = fetchMock.mock.calls[0];
  expect(url).toContain('/api/richieste/ia');
  expect(opzioni.body).toBe(body);
  expect(new Headers(opzioni.headers).has('Content-Type')).toBe(false);
});

it('continua a inviare il Content-Type JSON per i corpi non multipart', async () => {
  const fetchMock = vi.fn().mockResolvedValue({
    ok: true,
    status: 200,
    json: async () => ({ codiceRichiesta: 'REQ-sintetica' }),
  });
  vi.stubGlobal('fetch', fetchMock);

  await inviaRichiestaApi('/richieste', {
    method: 'POST',
    body: { descrizione: 'Richiesta sintetica' },
  });

  const [, opzioni] = fetchMock.mock.calls[0];
  expect(new Headers(opzioni.headers).get('Content-Type')).toBe('application/json');
});
