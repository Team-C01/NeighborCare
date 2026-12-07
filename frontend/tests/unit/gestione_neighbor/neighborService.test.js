import { afterEach, expect, it, vi } from 'vitest';
import { inviaRichiestaApi } from '../../../src/services/apiClient.js';
import {
  attivaNeighbor,
  disattivaNeighbor,
  registraNeighbor,
  ottieniNeighborsInAttesa,
  ottieniProfiloNeighbor,
  ottieniNeighborsVerificati,
  ottieniProfiloNeighborVerificato,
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

it('invia la registrazione Neighbor come multipart senza alterare i campi', async () => {
  const documento = new File(['%PDF-1.7'], 'documento.pdf', {
    type: 'application/pdf',
  });
  const dati = {
    nome: 'Ada',
    cognome: 'Rossi',
    dataNascita: '1990-01-01',
    indirizzo: 'Via Roma 1, Salerno',
    email: 'neighbor@example.test',
    password: 'Sicura-2026!',
    idComunita: 42,
    tipoDocumento: "Carta d'Identità Elettronica",
    codiceDocumento: 'AB12345CD',
    immagineDocumento: documento,
  };
  vi.mocked(inviaRichiestaApi).mockResolvedValueOnce(undefined);

  await registraNeighbor(dati);

  expect(inviaRichiestaApi).toHaveBeenCalledOnce();
  const [percorso, opzioni] = vi.mocked(inviaRichiestaApi).mock.calls[0];
  expect(percorso).toBe('/auth/registrazione');
  expect(opzioni.method).toBe('POST');
  expect(opzioni.body).toBeInstanceOf(FormData);
  for (const [nome, valore] of Object.entries(dati)) {
    const valoreInviato = opzioni.body.get(nome);
    if (valore instanceof File) {
      expect(valoreInviato).toMatchObject({
        name: valore.name,
        size: valore.size,
        type: valore.type,
      });
    } else {
      expect(valoreInviato).toBe(String(valore));
    }
  }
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

it('recupera l’elenco dei Neighbor verificati', async () => {
  const neighbors = [{ codiceNeighbor: 'NB0012', nome: 'Ada', cognome: 'Rossi' }];
  vi.mocked(inviaRichiestaApi).mockResolvedValueOnce(neighbors);

  await expect(ottieniNeighborsVerificati()).resolves.toBe(neighbors);
  expect(inviaRichiestaApi).toHaveBeenCalledWith('/coordinatore/neighbors/verificati');
});

it('codifica il codice Neighbor nel percorso del profilo verificato', async () => {
  const profilo = { codiceNeighbor: 'NB 12/à' };
  vi.mocked(inviaRichiestaApi).mockResolvedValueOnce(profilo);

  await expect(ottieniProfiloNeighborVerificato('NB 12/à')).resolves.toBe(profilo);
  expect(inviaRichiestaApi).toHaveBeenCalledWith(
    '/coordinatore/neighbors/verificati/NB%2012%2F%C3%A0',
  );
});

it('invia la disattivazione con POST e normalizza le note assenti', async () => {
  vi.mocked(inviaRichiestaApi).mockResolvedValueOnce(undefined);

  await expect(
    disattivaNeighbor('NB 12/à', {
      motivoDisattivazione: 'DIMISSIONI_VOLONTARIE',
      note: '',
    }),
  ).resolves.toBeUndefined();
  expect(inviaRichiestaApi).toHaveBeenCalledWith(
    '/coordinatore/neighbors/NB%2012%2F%C3%A0/disattivazione',
    {
      method: 'POST',
      body: {
        motivoDisattivazione: 'DIMISSIONI_VOLONTARIE',
        note: null,
      },
    },
  );
});

it('propaga gli errori HTTP della disattivazione', async () => {
  const errore = Object.assign(new Error('operazione non valida'), { status: 409 });
  vi.mocked(inviaRichiestaApi).mockRejectedValueOnce(errore);

  await expect(
    disattivaNeighbor('NB0012', {
      motivoDisattivazione: 'DIMISSIONI_VOLONTARIE',
      note: null,
    }),
  ).rejects.toBe(errore);
});
