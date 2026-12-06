import { act } from 'react';
import { createRoot } from 'react-dom/client';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import DashboardRuolo from '../../src/components/DashboardRuolo.jsx';
import NuovaRichiesta from '../../src/sottosistemi/gestione_richieste/pages/NuovaRichiesta.jsx';

const richiestaApi = vi.hoisted(() => ({
  creaRichiesta: vi.fn(),
  elaboraRichiestaConIA: vi.fn(),
  ottieniRichiesteMie: vi.fn(),
}));

vi.mock('../../src/sottosistemi/gestione_richieste/services/richiestaService.js', () => richiestaApi);

vi.mock('../../src/components/NavigazioneRuolo.jsx', () => ({
  default: () => <nav />,
}));

vi.mock('../../src/sottosistemi/gestione_neighbor/pages/ElencoNeighborInAttesa.jsx', () => ({
  default: () => <div />,
}));

let container;
let root;
let mediaRecorderDescriptor;

beforeEach(() => {
  globalThis.IS_REACT_ACT_ENVIRONMENT = true;
  richiestaApi.creaRichiesta.mockReset();
  richiestaApi.elaboraRichiestaConIA.mockReset();
  richiestaApi.ottieniRichiesteMie.mockResolvedValue([]);
  container = document.createElement('div');
  document.body.append(container);
  root = createRoot(container);
});

afterEach(async () => {
  if (root) {
    await act(async () => root.unmount());
    root = undefined;
  }
  vi.useRealTimers();
  container?.remove();
  container = undefined;
  globalThis.IS_REACT_ACT_ENVIRONMENT = false;
  delete navigator.mediaDevices;
  if (mediaRecorderDescriptor) {
    Object.defineProperty(window, 'MediaRecorder', mediaRecorderDescriptor);
    mediaRecorderDescriptor = undefined;
  } else {
    delete window.MediaRecorder;
  }
  vi.unstubAllGlobals();
  vi.restoreAllMocks();
  vi.clearAllMocks();
});

async function renderForm(props = {}) {
  await act(async () => root.render(<NuovaRichiesta {...props} />));
  return container;
}

async function renderDashboard() {
  await act(async () => root.render(
    <DashboardRuolo
      identita={{ nome: 'Ada', cognome: 'Rossi', ruolo: 'BENEFICIARIO' }}
      onLogout={vi.fn()}
      logoutInCorso={false}
    />,
  ));
  return container;
}

async function apriModuloDashboard() {
  await act(async () => {
    [...container.querySelectorAll('button')]
      .find((pulsante) => pulsante.textContent.trim() === 'Crea nuova Richiesta')
      .click();
  });
}

function cambiaValore(nome, valore) {
  const campo = container.querySelector(`[name="${nome}"]`);
  const prototipo = campo instanceof HTMLSelectElement
    ? HTMLSelectElement.prototype
    : campo instanceof HTMLTextAreaElement
      ? HTMLTextAreaElement.prototype
      : HTMLInputElement.prototype;
  const setter = Object.getOwnPropertyDescriptor(prototipo, 'value').set;
  setter.call(campo, valore);
  campo.dispatchEvent(new Event('input', { bubbles: true }));
  campo.dispatchEvent(new Event('change', { bubbles: true }));
}

async function compilaModulo() {
  await act(async () => {
    cambiaValore('tipologiaCommissione', 'Ritiro spesa');
    cambiaValore('descrizione', 'Ritiro di una spesa già preparata');
    cambiaValore('luogoRitiro', 'Via Roma 20, Salerno');
    cambiaValore('luogoConsegna', 'Via Verdi 15, Salerno');
    cambiaValore('dataRitiro', '2099-05-23');
    cambiaValore('dataConsegna', '2099-05-23');
    cambiaValore('fasciaOrariaRitiro', '10:00 - 11:00');
    cambiaValore('fasciaOrariaConsegna', '11:00 - 12:00');
  });
}

async function inviaModulo() {
  await act(async () => {
    container.querySelector('form').dispatchEvent(
      new Event('submit', { bubbles: true, cancelable: true }),
    );
  });
}

async function cliccaPulsante(testo) {
  await act(async () => {
    const pulsante = [...container.querySelectorAll('button')]
      .find((elemento) => elemento.textContent.trim() === testo);
    expect(pulsante).not.toBeUndefined();
    pulsante.click();
  });
}

async function completaElaborazioneIA() {
  const risultati = richiestaApi.elaboraRichiestaConIA.mock.results;
  const chiamataIA = risultati[risultati.length - 1]?.value;
  await act(async () => {
    await Promise.resolve();
    if (chiamataIA && typeof chiamataIA.then === 'function') {
      await chiamataIA.then(() => undefined, () => undefined);
    }
  });
}

function configuraMicrofono(payloadAudio = 'audio', errorePermesso = null) {
  const traccia = { stop: vi.fn() };
  const flusso = { getTracks: () => [traccia] };
  const getUserMedia = errorePermesso
    ? vi.fn().mockRejectedValue(errorePermesso)
    : vi.fn().mockResolvedValue(flusso);
  Object.defineProperty(navigator, 'mediaDevices', {
    configurable: true,
    value: { getUserMedia },
  });

  class RegistratoreFinto {
    static isTypeSupported = vi.fn(() => true);

    mimeType = 'audio/webm';
    state = 'inactive';
    ondataavailable;
    onstop;

    start() {
      this.state = 'recording';
    }

    stop() {
      this.state = 'inactive';
      queueMicrotask(() => {
        this.ondataavailable?.({
          data: new Blob([payloadAudio], { type: this.mimeType }),
        });
        this.onstop?.();
      });
    }
  }

  mediaRecorderDescriptor = Object.getOwnPropertyDescriptor(window, 'MediaRecorder');
  vi.stubGlobal('MediaRecorder', RegistratoreFinto);
  Object.defineProperty(window, 'MediaRecorder', {
    configurable: true,
    value: RegistratoreFinto,
  });
  let tempo = 0;
  vi.spyOn(Date, 'now').mockImplementation(() => {
    return tempo;
  });
  return {
    getUserMedia,
    avanzaTempo(millisecondi = 18000) {
      tempo += millisecondi;
    },
  };
}

async function generaRiepilogo(dati, payloadAudio = 'audio') {
  const microfono = configuraMicrofono(payloadAudio);
  richiestaApi.elaboraRichiestaConIA.mockResolvedValue(dati);
  await renderForm();
  await cliccaPulsante('Inserisci con la voce');
  await cliccaPulsante('Avvia registrazione');
  microfono.avanzaTempo();
  await cliccaPulsante('Ferma e continua');
  await completaElaborazioneIA();
  expect(richiestaApi.elaboraRichiestaConIA).toHaveBeenCalledOnce();
}

function datiRichiestaIA(overrides = {}) {
  return {
    tipologiaCommissione: 'Ritiro spesa',
    descrizione: 'Ritiro di una spesa già preparata',
    luogoRitiro: 'Via Roma 20, Salerno',
    luogoConsegna: 'Via Verdi 15, Salerno',
    dataRitiro: '23/05/2099',
    dataConsegna: '23/05/2099',
    fasciaOrariaRitiro: '10:00 - 11:00',
    fasciaOrariaConsegna: '11:00 - 12:00',
    ...overrides,
  };
}

it('espone gli otto campi e il catalogo definito per TC_B_02.15', async () => {
  await renderForm();

  expect(container.querySelectorAll('form [required]')).toHaveLength(8);
  expect(
    [...container.querySelector('#tipologiaCommissione').options].map((opzione) => opzione.value),
  ).toEqual([
    '',
    'Ritiro spesa',
    'Ritiro beni predisposti',
    'Piccola commissione personale',
    'Altro',
  ]);
});

it('TC_B_02.1 blocca la conferma con campi obbligatori mancanti', async () => {
  await renderForm();
  await inviaModulo();

  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    'Compila tutti i campi obbligatori.',
  );
  expect(richiestaApi.creaRichiesta).not.toHaveBeenCalled();
});

it.each([
  ['luogoRitiro', 'Via Roma, Salerno', 'Indirizzo di ritiro non valido'],
  ['luogoRitiro', '20, Salerno', 'Indirizzo di ritiro non valido'],
  ['luogoRitiro', `Via ${'R'.repeat(260)} 20, Salerno`, 'Indirizzo di ritiro non valido'],
  ['luogoConsegna', 'Via Verdi, Salerno', 'Indirizzo di consegna non valido'],
])('rifiuta un indirizzo non valido: %s %s', async (campo, indirizzo, messaggio) => {
  await renderForm();
  await compilaModulo();
  await act(async () => cambiaValore(campo, indirizzo));
  await inviaModulo();

  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    messaggio,
  );
  expect(richiestaApi.creaRichiesta).not.toHaveBeenCalled();
});

it('accetta un civico con suffisso alfabetico', async () => {
  const onCreata = vi.fn();
  richiestaApi.creaRichiesta.mockResolvedValue({ codiceRichiesta: 'REQ-123' });
  await renderForm({ onCreata });
  await compilaModulo();
  await act(async () => cambiaValore('luogoRitiro', 'Via Roma 20a, Salerno'));
  await inviaModulo();

  expect(richiestaApi.creaRichiesta).toHaveBeenCalledOnce();
  expect(onCreata).toHaveBeenCalledOnce();
});

it('rifiuta una data di consegna precedente alla data di ritiro', async () => {
  await renderForm();
  await compilaModulo();
  await act(async () => cambiaValore('dataConsegna', '2099-05-22'));
  await inviaModulo();

  expect(container.querySelector('#errore-dataConsegna')?.textContent).toContain(
    'La data di consegna non può precedere la data di ritiro.',
  );
  expect(richiestaApi.creaRichiesta).not.toHaveBeenCalled();
});

it('rimuove l’errore del campo dopo la correzione del valore', async () => {
  await renderForm();
  await compilaModulo();
  await act(async () => cambiaValore('descrizione', 'Spesa'));
  await inviaModulo();
  expect(container.querySelector('#errore-descrizione')).not.toBeNull();

  await act(async () => cambiaValore('descrizione', 'Ritiro di una spesa già preparata'));

  expect(container.querySelector('#errore-descrizione')).toBeNull();
  expect(container.querySelector('[name="descrizione"]').getAttribute('aria-invalid'))
    .toBe('false');
});

it.each([
  [
    { status: 400, data: { messaggio: 'Luogo di consegna non valido' } },
    'luogoConsegna',
    'Dati non validi: Luogo di consegna non valido',
  ],
  [
    { status: 400, data: { message: 'Luogo di ritiro non valido' } },
    'luogoRitiro',
    'Dati non validi: Luogo di ritiro non valido',
  ],
  [
    { status: 400 },
    null,
    'I dati inseriti non sono validi. Controlla i campi del modulo.',
  ],
])('mostra il feedback corretto per una richiesta non valida', async (errore, campo, messaggio) => {
  richiestaApi.creaRichiesta.mockRejectedValueOnce(errore);
  await renderForm();
  await compilaModulo();
  await inviaModulo();

  expect(container.querySelector('[role="alert"]')?.textContent).toBe(messaggio);
  if (campo) {
    expect(container.querySelector(`#errore-${campo}`)).not.toBeNull();
  } else {
    expect(container.querySelector('#errore-luogoConsegna')).toBeNull();
    expect(container.querySelector('#errore-luogoRitiro')).toBeNull();
  }
});

it('TC_B_02.15 mostra nella dashboard la conferma accessibile restituita dal servizio', async () => {
  const risultato = {
    codiceRichiesta: 'REQ-23052027-0099',
    stato: 'IN_ATTESA',
    messaggio: 'Richiesta REQ-23052027-0099 creata con successo',
  };
  richiestaApi.creaRichiesta.mockResolvedValue(risultato);
  await renderDashboard();
  await apriModuloDashboard();
  await compilaModulo();
  await inviaModulo();

  expect(richiestaApi.creaRichiesta).toHaveBeenCalledWith({
    tipologiaCommissione: 'Ritiro spesa',
    descrizione: 'Ritiro di una spesa già preparata',
    luogoRitiro: 'Via Roma 20, Salerno',
    luogoConsegna: 'Via Verdi 15, Salerno',
    dataRitiro: '23/05/2099',
    dataConsegna: '23/05/2099',
    fasciaOrariaRitiro: '10:00 - 11:00',
    fasciaOrariaConsegna: '11:00 - 12:00',
  });
  const conferma = container.querySelector('[role="status"]');
  expect(conferma).not.toBeNull();
  expect(conferma.textContent).toBe(risultato.messaggio);
});

it('TC_B_02 annulla il modulo senza effettuare chiamate API', async () => {
  const onAnnulla = vi.fn();
  await renderForm({ onAnnulla });
  await compilaModulo();

  await act(async () => {
    [...container.querySelectorAll('button')]
      .find((pulsante) => pulsante.textContent.trim() === 'Annulla')
      .click();
  });

  expect(onAnnulla).toHaveBeenCalledOnce();
  expect(richiestaApi.creaRichiesta).not.toHaveBeenCalled();
});

it('TC_B_02 mostra un feedback accessibile in caso di errore di rete', async () => {
  richiestaApi.creaRichiesta.mockRejectedValue(new TypeError('network unavailable'));
  await renderDashboard();
  await apriModuloDashboard();
  await compilaModulo();
  await inviaModulo();

  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    'Errore di rete durante l’invio.',
  );
  expect(container.querySelector('[role="status"]')).toBeNull();
});

it('TC_B_14.1 propone il fallback manuale se il permesso microfono è negato', async () => {
  const { getUserMedia } = configuraMicrofono(
    'audio',
    new DOMException('Permission denied', 'NotAllowedError'),
  );
  await renderForm();
  await cliccaPulsante('Inserisci con la voce');
  await cliccaPulsante('Avvia registrazione');

  expect(getUserMedia).toHaveBeenCalledOnce();
  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    'Impossibile accedere al microfono.',
  );
  expect(richiestaApi.elaboraRichiestaConIA).not.toHaveBeenCalled();
  await cliccaPulsante('Compila manualmente');
  expect(container.querySelector('form')).not.toBeNull();
});

it('TC_B_14.2 non invia registrazioni vuote al servizio IA', async () => {
  const microfono = configuraMicrofono('');
  await renderForm();
  await cliccaPulsante('Inserisci con la voce');
  await cliccaPulsante('Avvia registrazione');
  microfono.avanzaTempo();
  await cliccaPulsante('Ferma e continua');
  await completaElaborazioneIA();

  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    'La registrazione è vuota.',
  );
  expect(richiestaApi.elaboraRichiestaConIA).not.toHaveBeenCalled();
  expect(richiestaApi.creaRichiesta).not.toHaveBeenCalled();
});

it('accetta la durata massima di 120 secondi', async () => {
  const microfono = configuraMicrofono();
  richiestaApi.elaboraRichiestaConIA.mockResolvedValue(datiRichiestaIA());
  await renderForm();
  await cliccaPulsante('Inserisci con la voce');
  await cliccaPulsante('Avvia registrazione');
  microfono.avanzaTempo(120000);
  await cliccaPulsante('Ferma e continua');
  await completaElaborazioneIA();

  expect(richiestaApi.elaboraRichiestaConIA).toHaveBeenCalledWith(expect.any(Blob), 120);
  expect(container.textContent).toContain('Riepilogo della richiesta vocale');
});

it('interrompe automaticamente la registrazione oltre 120 secondi e invia solo il limite', async () => {
  vi.useFakeTimers();
  const microfono = configuraMicrofono();
  richiestaApi.elaboraRichiestaConIA.mockResolvedValue(datiRichiestaIA());
  await renderForm();
  await cliccaPulsante('Inserisci con la voce');
  await cliccaPulsante('Avvia registrazione');
  microfono.avanzaTempo(121000);
  await act(async () => {
    await vi.advanceTimersByTimeAsync(120000);
  });
  await completaElaborazioneIA();

  expect(richiestaApi.elaboraRichiestaConIA).toHaveBeenCalledOnce();
  expect(richiestaApi.elaboraRichiestaConIA).toHaveBeenCalledWith(expect.any(Blob), 120);
  expect(richiestaApi.creaRichiesta).not.toHaveBeenCalled();
});

it('consente di ripetere la registrazione dopo un errore IA', async () => {
  const microfono = configuraMicrofono();
  richiestaApi.elaboraRichiestaConIA
    .mockRejectedValueOnce(new TypeError('service unavailable'))
    .mockResolvedValueOnce(datiRichiestaIA());
  await renderForm();
  await cliccaPulsante('Inserisci con la voce');
  await cliccaPulsante('Avvia registrazione');
  microfono.avanzaTempo();
  await cliccaPulsante('Ferma e continua');
  await completaElaborazioneIA();
  expect(container.querySelector('[role="alert"]')).not.toBeNull();

  await cliccaPulsante('Avvia registrazione');
  microfono.avanzaTempo();
  await cliccaPulsante('Ferma e continua');
  await completaElaborazioneIA();

  expect(richiestaApi.elaboraRichiestaConIA).toHaveBeenCalledTimes(2);
  expect(container.textContent).toContain('Riepilogo della richiesta vocale');
  expect(richiestaApi.creaRichiesta).not.toHaveBeenCalled();
});

it('annulla il flusso vocale senza riepilogo o persistenza', async () => {
  const onAnnulla = vi.fn();
  await renderForm({ onAnnulla });
  await cliccaPulsante('Inserisci con la voce');
  await cliccaPulsante('Annulla');

  expect(onAnnulla).toHaveBeenCalledOnce();
  expect(richiestaApi.elaboraRichiestaConIA).not.toHaveBeenCalled();
  expect(richiestaApi.creaRichiesta).not.toHaveBeenCalled();
  expect(container.textContent).not.toContain('Riepilogo della richiesta vocale');
});

it('TC_B_14.4 offre il modulo manuale quando il servizio IA non è disponibile', async () => {
  const microfono = configuraMicrofono();
  richiestaApi.elaboraRichiestaConIA.mockRejectedValue(new TypeError('service unavailable'));
  await renderForm();
  await cliccaPulsante('Inserisci con la voce');
  await cliccaPulsante('Avvia registrazione');
  microfono.avanzaTempo();
  await cliccaPulsante('Ferma e continua');
  await completaElaborazioneIA();

  expect(richiestaApi.elaboraRichiestaConIA).toHaveBeenCalledOnce();
  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    'compila il modulo manualmente',
  );
  expect(richiestaApi.creaRichiesta).not.toHaveBeenCalled();
  await cliccaPulsante('Compila manualmente');
  expect(container.querySelector('form')).not.toBeNull();
});

it('TC_B_14.5 non mostra il riepilogo né salva quando la trascrizione fallisce', async () => {
  const microfono = configuraMicrofono();
  richiestaApi.elaboraRichiestaConIA.mockRejectedValue(new Error('transcription failed'));
  await renderForm();
  await cliccaPulsante('Inserisci con la voce');
  await cliccaPulsante('Avvia registrazione');
  microfono.avanzaTempo();
  await cliccaPulsante('Ferma e continua');
  await completaElaborazioneIA();

  expect(richiestaApi.elaboraRichiestaConIA).toHaveBeenCalledOnce();
  expect(container.textContent).not.toContain('Riepilogo della richiesta vocale');
  expect(container.querySelector('[role="alert"]')).not.toBeNull();
  expect(richiestaApi.creaRichiesta).not.toHaveBeenCalled();
});

it('TC_B_14.7 non conferma un riepilogo IA modificato con dati non validi', async () => {
  await generaRiepilogo(datiRichiestaIA());
  await act(async () => cambiaValore('descrizione', 'Spesa'));
  await inviaModulo();

  expect(container.querySelector('[role="alert"]')).not.toBeNull();
  expect(richiestaApi.creaRichiesta).not.toHaveBeenCalled();
});

it('TC_B_14.8 salva una sola volta il riepilogo IA modificato e valido', async () => {
  const risultato = {
    codiceRichiesta: 'REQ-23052027-0099',
    stato: 'IN_ATTESA',
    messaggio: 'Richiesta REQ-23052027-0099 creata con successo',
  };
  richiestaApi.creaRichiesta.mockResolvedValue(risultato);
  await generaRiepilogo(datiRichiestaIA());
  expect(richiestaApi.creaRichiesta).not.toHaveBeenCalled();
  await act(async () => cambiaValore('fasciaOrariaConsegna', '18:00 - 19:00'));
  await inviaModulo();

  expect(richiestaApi.creaRichiesta).toHaveBeenCalledOnce();
  expect(richiestaApi.creaRichiesta).toHaveBeenCalledWith({
    ...datiRichiestaIA(),
    dataRitiro: '23/05/2099',
    dataConsegna: '23/05/2099',
    fasciaOrariaConsegna: '18:00 - 19:00',
  });
});

it('TC_B_14.9 mostra il riepilogo IA e persiste solo dopo conferma esplicita', async () => {
  const risultato = {
    codiceRichiesta: 'REQ-23052027-0099',
    stato: 'IN_ATTESA',
    messaggio: 'Richiesta REQ-23052027-0099 creata con successo',
  };
  const microfono = configuraMicrofono();
  richiestaApi.elaboraRichiestaConIA.mockResolvedValue(datiRichiestaIA());
  richiestaApi.creaRichiesta.mockResolvedValue(risultato);
  await renderDashboard();
  await apriModuloDashboard();
  await cliccaPulsante('Inserisci con la voce');
  await cliccaPulsante('Avvia registrazione');
  microfono.avanzaTempo(22000);
  await cliccaPulsante('Ferma e continua');
  await completaElaborazioneIA();

  expect(richiestaApi.elaboraRichiestaConIA).toHaveBeenCalledWith(expect.any(Blob), 22);
  expect(container.textContent).toContain('Riepilogo della richiesta vocale');
  expect(richiestaApi.creaRichiesta).not.toHaveBeenCalled();
  await inviaModulo();

  expect(richiestaApi.creaRichiesta).toHaveBeenCalledOnce();
  expect(richiestaApi.creaRichiesta).toHaveBeenCalledWith({
    ...datiRichiestaIA(),
    dataRitiro: '23/05/2099',
    dataConsegna: '23/05/2099',
  });
  expect(container.querySelector('[role="status"]')?.textContent).toBe(risultato.messaggio);
});
