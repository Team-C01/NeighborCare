import { act, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import ChatRichiesta from '../../../src/sottosistemi/gestione_comunicazione/pages/ChatRichiesta.jsx';

const chatService = vi.hoisted(() => ({
  inviaMessaggio: vi.fn(),
  ottieniChat: vi.fn(),
}));

vi.mock(
  '../../../src/sottosistemi/gestione_comunicazione/services/chatService.js',
  () => chatService,
);

const conversazione = {
  idChat: 4,
  idRichiesta: 12,
  solaLettura: false,
  messaggi: [
    {
      idMessaggio: 8,
      testo: 'Indicazioni per il ritiro',
      mio: false,
      dataOra: '2026-12-04T17:00:00',
    },
    { idMessaggio: 9, testo: 'Grazie, ricevuto', mio: true, dataOra: 'data non valida' },
  ],
};

let container;
let root;

async function renderChat(props = {}) {
  globalThis.IS_REACT_ACT_ENVIRONMENT = true;
  container = document.createElement('div');
  document.body.append(container);
  root = createRoot(container);

  await act(async () => {
    root.render(
      <ChatRichiesta
        idRichiesta={12}
        codiceRichiesta="REQ-25122027-0150"
        onChiudi={vi.fn()}
        {...props}
      />,
    );
    await Promise.resolve();
    await Promise.resolve();
    await Promise.resolve();
  });
  return container;
}

async function cambiaBozza(valore) {
  const textarea = container.querySelector('#testo-messaggio');
  const setter = Object.getOwnPropertyDescriptor(
    HTMLTextAreaElement.prototype,
    'value',
  ).set;
  await act(async () => {
    setter.call(textarea, valore);
    textarea.dispatchEvent(new Event('input', { bubbles: true }));
  });
}

async function invia() {
  await act(async () => {
    container.querySelector('form').dispatchEvent(
      new Event('submit', { bubbles: true, cancelable: true }),
    );
    await Promise.resolve();
    await Promise.resolve();
  });
}

beforeEach(() => {
  vi.clearAllMocks();
  chatService.ottieniChat.mockResolvedValue(conversazione);
  chatService.inviaMessaggio.mockResolvedValue({
    idMessaggio: 10,
    testo: 'Nuovo messaggio',
    mio: true,
    dataOra: null,
  });
});

afterEach(async () => {
  if (root) {
    await act(async () => root.unmount());
    root = undefined;
  }
  container?.remove();
  container = undefined;
  vi.useRealTimers();
  globalThis.IS_REACT_ACT_ENVIRONMENT = false;
});

it('TC_B_15.8: mostra la cronologia completa e aggiunge il messaggio inviato', async () => {
  const app = await renderChat();

  expect(chatService.ottieniChat).toHaveBeenCalledWith(12);
  expect(app.textContent).toContain('Indicazioni per il ritiro');
  expect(app.textContent).toContain('Grazie, ricevuto');
  expect(app.textContent).toContain('data non valida');

  await cambiaBozza('Nuovo messaggio');
  await invia();

  expect(chatService.inviaMessaggio).toHaveBeenCalledWith(12, 'Nuovo messaggio');
  expect(app.textContent).toContain('Nuovo messaggio');
  expect(app.querySelector('#testo-messaggio').value).toBe('');
  expect(app.textContent).toContain('Messaggio inviato.');
});

it.each(['', '      '])('TC_B_15.6: blocca l’invio del testo vuoto o di soli spazi', async (testo) => {
  const app = await renderChat();
  await cambiaBozza(testo);

  expect(app.querySelector('button[type="submit"]').disabled).toBe(true);
  expect(app.textContent).toContain('Indicazioni per il ritiro');
  expect(chatService.inviaMessaggio).not.toHaveBeenCalled();
});

it('TC_B_15.7: blocca il testo oltre 255 caratteri senza perderlo', async () => {
  const app = await renderChat();
  const testo = 'x'.repeat(256);
  await cambiaBozza(testo);

  expect(app.querySelector('#testo-messaggio').value).toBe(testo);
  expect(app.querySelector('button[type="submit"]').disabled).toBe(true);
  expect(app.textContent).toContain('256/255 caratteri');
  expect(chatService.inviaMessaggio).not.toHaveBeenCalled();
});

it('TC_B_15.5: mantiene la consultazione ma non mostra la composizione in sola lettura', async () => {
  chatService.ottieniChat.mockResolvedValue({
    ...conversazione,
    solaLettura: true,
  });
  const app = await renderChat();

  expect(app.textContent).toContain('solo per la consultazione');
  expect(app.textContent).toContain('Indicazioni per il ritiro');
  expect(app.querySelector('textarea')).toBeNull();
  expect(app.querySelector('form')).toBeNull();
});

it('mantiene la bozza, mostra l’errore di rete e consente il retry', async () => {
  const app = await renderChat();
  chatService.inviaMessaggio
    .mockRejectedValueOnce(new TypeError('Connessione assente'))
    .mockResolvedValueOnce({
      idMessaggio: 10,
      testo: 'Riprovato',
      mio: true,
      dataOra: null,
    });

  await cambiaBozza('Riprovato');
  await invia();

  expect(app.querySelector('[role="alert"]')?.textContent).toContain(
    'Il testo digitato è conservato',
  );
  expect(app.querySelector('#testo-messaggio').value).toBe('Riprovato');
  expect(app.querySelector('button[type="submit"]').textContent).toBe('Riprova invio');
  expect(app.textContent).toContain('Indicazioni per il ritiro');

  await invia();

  expect(chatService.inviaMessaggio).toHaveBeenCalledTimes(2);
  expect(app.querySelector('#testo-messaggio').value).toBe('');
  expect(app.textContent).toContain('Riprovato');
});

it.each([
  [401, 'Accedi di nuovo'],
  [403, 'Non sei autorizzato'],
  [404, 'Non sei autorizzato'],
  [409, 'La chat non è disponibile'],
  [400, 'Il messaggio deve contenere'],
  [500, 'Non è stato possibile caricare la chat'],
])('mostra il feedback HTTP %s e consente di riprovare il caricamento', async (status, feedback) => {
  chatService.ottieniChat
    .mockRejectedValueOnce(Object.assign(new Error('Errore HTTP'), { status }))
    .mockResolvedValueOnce(conversazione);
  const app = await renderChat();

  expect(app.querySelector('[role="alert"]')?.textContent).toContain(feedback);
  await act(async () => {
    [...app.querySelectorAll('button')].find(
      (button) => button.textContent.trim() === 'Riprova',
    ).click();
    await Promise.resolve();
    await Promise.resolve();
    await Promise.resolve();
  });

  expect(chatService.ottieniChat).toHaveBeenCalledTimes(2);
  expect(app.textContent).toContain('Indicazioni per il ritiro');
});

it('preserva la cronologia se fallisce un aggiornamento periodico', async () => {
  vi.useFakeTimers();
  chatService.ottieniChat
    .mockResolvedValueOnce(conversazione)
    .mockRejectedValueOnce(new TypeError('Connessione assente'));
  const app = await renderChat();

  await act(async () => {
    await vi.advanceTimersByTimeAsync(5000);
  });

  expect(app.textContent).toContain('Indicazioni per il ritiro');
  expect(app.querySelector('[role="alert"]')?.textContent).toContain(
    'aggiornare la chat',
  );
});

it('aggiorna periodicamente la cronologia e interrompe il polling alla chiusura', async () => {
  vi.useFakeTimers();
  chatService.ottieniChat
    .mockResolvedValueOnce(conversazione)
    .mockResolvedValueOnce({
      ...conversazione,
      messaggi: [
        ...conversazione.messaggi,
        { idMessaggio: 10, testo: 'Aggiornamento Neighbor', mio: false, dataOra: null },
      ],
    });
  function ChatConChiusura() {
    const [aperta, setAperta] = useState(true);
    return aperta
      ? <ChatRichiesta idRichiesta={12} codiceRichiesta="REQ-12" onChiudi={() => setAperta(false)} />
      : <p>Richiesta</p>;
  }

  globalThis.IS_REACT_ACT_ENVIRONMENT = true;
  container = document.createElement('div');
  document.body.append(container);
  root = createRoot(container);

  await act(async () => {
    root.render(<ChatConChiusura />);
    await Promise.resolve();
    await Promise.resolve();
    await Promise.resolve();
  });
  expect(chatService.ottieniChat).toHaveBeenCalledTimes(1);

  await act(async () => {
    await vi.advanceTimersByTimeAsync(5000);
  });
  expect(chatService.ottieniChat).toHaveBeenCalledTimes(2);
  expect(container.textContent).toContain('Aggiornamento Neighbor');

  await act(async () => {
    [...container.querySelectorAll('button')].find(
      (button) => button.textContent.includes('Torna alla richiesta'),
    ).click();
  });
  await act(async () => {
    await vi.advanceTimersByTimeAsync(10000);
  });

  expect(container.textContent).toBe('Richiesta');
  expect(chatService.ottieniChat).toHaveBeenCalledTimes(2);
});

it('consente di chiudere la chat senza inviare la bozza', async () => {
  const onChiudi = vi.fn();
  const onBozzaChange = vi.fn();
  const app = await renderChat({ onChiudi, onBozzaChange });
  await cambiaBozza('Bozza non inviata');

  await act(async () => {
    [...app.querySelectorAll('button')].find(
      (button) => button.textContent.includes('Torna alla richiesta'),
    ).click();
  });

  expect(onBozzaChange).toHaveBeenLastCalledWith('Bozza non inviata');
  expect(onChiudi).toHaveBeenCalledOnce();
  expect(chatService.inviaMessaggio).not.toHaveBeenCalled();
});
