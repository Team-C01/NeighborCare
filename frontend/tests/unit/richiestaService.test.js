import { beforeEach, expect, it, vi } from 'vitest';
import { inviaRichiestaApi } from '../../src/services/apiClient.js';
import {
  accettaRichiesta,
  creaRichiesta,
  elaboraRichiestaConIA,
  ottieniDettagliParziali,
  ottieniRichiesteDisponibili,
  ottieniRichiesteMie,
} from '../../src/sottosistemi/gestione_richieste/services/richiestaService.js';

const api = vi.hoisted(() => ({
  inviaRichiestaApi: vi.fn(),
}));

vi.mock('../../src/services/apiClient.js', () => api);

beforeEach(() => {
  vi.clearAllMocks();
});

it('creaRichiesta invia i dati del modulo al servizio Richieste', () => {
  const dati = {
    tipologiaCommissione: 'Ritiro spesa',
    descrizione: 'Ritiro di una spesa già preparata',
  };

  creaRichiesta(dati);

  expect(inviaRichiestaApi).toHaveBeenCalledWith('/richieste', {
    method: 'POST',
    body: dati,
  });
});

it('elaboraRichiestaConIA invia audio e durata nel multipart approvato', async () => {
  const audio = new Blob(['audio sintetico'], { type: 'audio/webm' });

  await elaboraRichiestaConIA(audio, 18);

  expect(inviaRichiestaApi).toHaveBeenCalledOnce();
  const [percorso, richiesta] = inviaRichiestaApi.mock.calls[0];
  expect(percorso).toBe('/richieste/ia');
  expect(richiesta.method).toBe('POST');
  expect(richiesta.body).toBeInstanceOf(FormData);
  expect(richiesta.body.get('durataSecondi')).toBe('18');
  expect(richiesta.body.get('audio')).toBeInstanceOf(Blob);
  expect(richiesta.body.get('audio').type).toBe('audio/webm');
});

it('elaboraRichiestaConIA propaga il feedback di errore del client API', async () => {
  const errore = new TypeError('service unavailable');
  inviaRichiestaApi.mockRejectedValueOnce(errore);

  await expect(
    elaboraRichiestaConIA(new Blob(['audio sintetico'], { type: 'audio/webm' }), 18),
  ).rejects.toBe(errore);
});

it('ottieniRichiesteMie consulta solo le richieste del beneficiario', () => {
  ottieniRichiesteMie();

  expect(inviaRichiestaApi).toHaveBeenCalledWith('/richieste/mie');
});

it('ottieniRichiesteDisponibili consulta la bacheca della comunità', () => {
  ottieniRichiesteDisponibili();

  expect(inviaRichiestaApi).toHaveBeenCalledWith('/richieste/comunita');
});

it('ottieniDettagliParziali codifica l’identificativo della richiesta', () => {
  ottieniDettagliParziali('REQ/12');

  expect(inviaRichiestaApi).toHaveBeenCalledWith(
    '/richieste/REQ%2F12/dettagli',
  );
});

it('accettaRichiesta invia una richiesta POST per la presa in carico', () => {
  accettaRichiesta(12);

  expect(inviaRichiestaApi).toHaveBeenCalledWith('/richieste/12/accetta', {
    method: 'POST',
  });
});
