import { beforeEach, expect, it, vi } from 'vitest';
import { inviaRichiestaApi } from '../../src/services/apiClient.js';
import {
  creaRichiesta,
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

it('ottieniRichiesteMie consulta solo le richieste del beneficiario', () => {
  ottieniRichiesteMie();

  expect(inviaRichiestaApi).toHaveBeenCalledWith('/richieste/mie');
});
