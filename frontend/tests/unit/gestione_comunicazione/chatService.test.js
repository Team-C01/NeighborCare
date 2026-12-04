import { beforeEach, expect, it, vi } from 'vitest';
import { inviaRichiestaApi } from '../../../src/services/apiClient.js';
import {
  inviaMessaggio,
  ottieniChat,
  ottieniMessaggi,
} from '../../../src/sottosistemi/gestione_comunicazione/services/chatService.js';

vi.mock('../../../src/services/apiClient.js', () => ({
  inviaRichiestaApi: vi.fn(),
}));

beforeEach(() => {
  vi.clearAllMocks();
});

it('recupera la chat e la cronologia della richiesta selezionata', async () => {
  const chat = { idChat: 4, messaggi: [{ idMessaggio: 9, testo: 'Ciao' }] };
  vi.mocked(inviaRichiestaApi).mockResolvedValueOnce(chat);

  await expect(ottieniChat('REQ/12')).resolves.toBe(chat);
  expect(inviaRichiestaApi).toHaveBeenCalledWith('/richieste/REQ%2F12/chat');
});

it('recupera i messaggi attraverso il percorso dedicato', async () => {
  const messaggi = [{ idMessaggio: 9, testo: 'Ciao' }];
  vi.mocked(inviaRichiestaApi).mockResolvedValueOnce(messaggi);

  await expect(ottieniMessaggi(12)).resolves.toBe(messaggi);
  expect(inviaRichiestaApi).toHaveBeenCalledWith('/richieste/12/chat/messaggi');
});

it.each([
  ['HTTP', Object.assign(new Error('Accesso negato'), { status: 403 })],
  ['rete', new TypeError('Connessione non disponibile')],
])('propaga gli errori %s durante la lettura dei messaggi', async (_tipo, errore) => {
  vi.mocked(inviaRichiestaApi).mockRejectedValueOnce(errore);

  await expect(ottieniMessaggi(12)).rejects.toBe(errore);
});

it('invia il testo della bozza con POST', async () => {
  const risposta = { idMessaggio: 10, testo: 'Messaggio sintetico' };
  vi.mocked(inviaRichiestaApi).mockResolvedValueOnce(risposta);

  await expect(inviaMessaggio(12, 'Messaggio sintetico')).resolves.toBe(risposta);
  expect(inviaRichiestaApi).toHaveBeenCalledWith(
    '/richieste/12/chat/messaggi',
    {
      method: 'POST',
      body: { testo: 'Messaggio sintetico' },
    },
  );
});

it.each([
  ['HTTP', Object.assign(new Error('Richiesta non autorizzata'), { status: 403 })],
  ['rete', new TypeError('Connessione non disponibile')],
])('propaga gli errori %s durante la lettura della chat', async (_tipo, errore) => {
  vi.mocked(inviaRichiestaApi).mockRejectedValueOnce(errore);

  await expect(ottieniChat(12)).rejects.toBe(errore);
});

it.each([
  ['HTTP', Object.assign(new Error('Conflitto'), { status: 409 })],
  ['rete', new TypeError('Connessione non disponibile')],
])('propaga gli errori %s durante l’invio', async (_tipo, errore) => {
  vi.mocked(inviaRichiestaApi).mockRejectedValueOnce(errore);

  await expect(inviaMessaggio(12, 'Testo sintetico')).rejects.toBe(errore);
});
