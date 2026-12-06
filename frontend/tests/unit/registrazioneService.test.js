import { beforeEach, expect, it, vi } from 'vitest';
import { inviaRichiestaApi } from '../../src/services/apiClient.js';
import {
  cercaComunita,
  registraBeneficiario,
} from '../../src/sottosistemi/gestione_utenti/services/registrazioneService.js';

const api = vi.hoisted(() => ({
  inviaRichiestaApi: vi.fn(),
}));

vi.mock('../../src/services/apiClient.js', () => api);

beforeEach(() => {
  vi.clearAllMocks();
});

it('cerca le comunità codificando query con spazi e caratteri speciali', async () => {
  const risultati = [{ idComunita: 42, nome: 'Comunità sintetica' }];
  inviaRichiestaApi.mockResolvedValue(risultati);

  await expect(cercaComunita('Salerno & città+%')).resolves.toBe(risultati);

  expect(inviaRichiestaApi).toHaveBeenCalledWith(
    '/comunita/ricerca?q=Salerno%20%26%20citt%C3%A0%2B%25',
  );
});

it('propaga gli errori restituiti dalla ricerca delle comunità', async () => {
  const errore = new TypeError('Servizio non disponibile');
  inviaRichiestaApi.mockRejectedValue(errore);

  await expect(cercaComunita('Salerno')).rejects.toBe(errore);
});

it('invia i dati di registrazione al relativo endpoint', () => {
  const dati = {
    nome: 'Beneficiaria',
    cognome: 'Sintetica',
    email: 'beneficiaria@example.test',
    idComunita: 42,
  };

  registraBeneficiario(dati);

  expect(inviaRichiestaApi).toHaveBeenCalledWith('/auth/registrazione', {
    method: 'POST',
    body: dati,
  });
});

it('propaga gli errori restituiti dalla registrazione', async () => {
  const errore = Object.assign(new Error('Email già registrata'), {
    status: 409,
  });
  inviaRichiestaApi.mockRejectedValue(errore);

  await expect(
    registraBeneficiario({ email: 'beneficiaria@example.test' }),
  ).rejects.toBe(errore);
});
