import { useEffect, useRef, useState } from 'react';
import { creaRichiesta, elaboraRichiestaConIA } from '../services/richiestaService.js';
import './bacheca-richieste.css';

const TIPOLOGIE = [
  'Ritiro spesa',
  'Ritiro beni predisposti',
  'Piccola commissione personale',
  'Altro',
];

const FASCE = Array.from({ length: 11 }, (_, indice) => {
  const inizio = indice + 8;
  return `${inizio}:00 - ${inizio + 1}:00`;
});
const DURATA_MASSIMA_SECONDI = 120;
const TIPI_AUDIO = ['audio/webm;codecs=opus', 'audio/ogg;codecs=opus', 'audio/mp4'];

const VALORI_INIZIALI = {
  tipologiaCommissione: '',
  descrizione: '',
  luogoRitiro: '',
  luogoConsegna: '',
  dataRitiro: '',
  dataConsegna: '',
  fasciaOrariaRitiro: '',
  fasciaOrariaConsegna: '',
};

function formatoDataApi(dataIso) {
  const corrispondenza = /^(\d{4})-(\d{2})-(\d{2})$/.exec(dataIso);
  if (!corrispondenza) {
    throw new Error('Formato data del modulo non valido');
  }
  const [, anno, mese, giorno] = corrispondenza;
  return `${giorno}/${mese}/${anno}`;
}

function formatoDataModulo(dataApi) {
  const corrispondenza = /^(\d{2})\/(\d{2})\/(\d{4})$/.exec(dataApi || '');
  if (!corrispondenza) {
    return '';
  }
  const [, giorno, mese, anno] = corrispondenza;
  return `${anno}-${mese}-${giorno}`;
}

function indirizzoValido(valore) {
  const testo = String(valore || '').trim();
  if (!testo || testo.length > 255) {
    return false;
  }
  const parti = testo.split(',');
  const paroleVia = parti[0].trim().split(/\s+/);
  const numeroCivico = paroleVia.pop() || '';
  return parti.length === 2
    && paroleVia.length > 0
    && /^\d+[a-zA-Z]?$/.test(numeroCivico)
    && Boolean(parti[1].trim());
}

function validaCampiModulo(dati) {
  const errori = {};

  if (!String(dati.tipologiaCommissione).trim()) {
    errori.tipologiaCommissione = 'Seleziona la tipologia di commissione.';
  }

  const descrizione = String(dati.descrizione).trim();
  if (!descrizione) {
    errori.descrizione = 'Inserisci la descrizione della richiesta.';
  } else if (descrizione.length < 10 || descrizione.length > 1025) {
    errori.descrizione = 'La descrizione deve contenere da 10 a 1025 caratteri.';
  }

  if (!String(dati.luogoRitiro).trim()) {
    errori.luogoRitiro = 'Inserisci il luogo di ritiro.';
  } else if (!indirizzoValido(dati.luogoRitiro)) {
    errori.luogoRitiro = 'Indirizzo di ritiro non valido: usa il formato "Via/Piazza numero, Città" (es. Via Roma 20, Salerno).';
  }

  if (!String(dati.luogoConsegna).trim()) {
    errori.luogoConsegna = 'Inserisci il luogo di consegna.';
  } else if (!indirizzoValido(dati.luogoConsegna)) {
    errori.luogoConsegna = 'Indirizzo di consegna non valido: usa il formato "Via/Piazza numero, Città" (es. Via Verdi 15, Salerno).';
  }
  if (!String(dati.dataRitiro).trim()) {
    errori.dataRitiro = 'Seleziona la data di ritiro.';
  }
  if (!String(dati.fasciaOrariaRitiro).trim()) {
    errori.fasciaOrariaRitiro = 'Seleziona la fascia oraria di ritiro.';
  }
  if (!String(dati.dataConsegna).trim()) {
    errori.dataConsegna = 'Seleziona la data di consegna.';
  } else if (dati.dataRitiro && dati.dataConsegna < dati.dataRitiro) {
    errori.dataConsegna = 'La data di consegna non può precedere la data di ritiro.';
  }
  if (!String(dati.fasciaOrariaConsegna).trim()) {
    errori.fasciaOrariaConsegna = 'Seleziona la fascia oraria di consegna.';
  }

  return errori;
}

function NuovaRichiesta({ onAnnulla, onCreata, modalitaIniziale = 'manuale' }) {
  const [dati, setDati] = useState(VALORI_INIZIALI);
  const [errore, setErrore] = useState('');
  const [erroriCampi, setErroriCampi] = useState({});
  const [erroreIA, setErroreIA] = useState('');
  const [invioInCorso, setInvioInCorso] = useState(false);
  const [elaborazioneInCorso, setElaborazioneInCorso] = useState(false);
  const [registrazioneInCorso, setRegistrazioneInCorso] = useState(false);
  const [secondiRegistrazione, setSecondiRegistrazione] = useState(0);
  const [modalita, setModalita] = useState(modalitaIniziale);
  const [riepilogoIA, setRiepilogoIA] = useState(false);
  const registratoreRef = useRef(null);
  const flussoRef = useRef(null);
  const partiAudioRef = useRef([]);
  const inizioRegistrazioneRef = useRef(0);
  const timerRef = useRef(null);
  const intervalloRef = useRef(null);
  const attivoRef = useRef(true);

  useEffect(() => {
    attivoRef.current = true;
    return () => {
      attivoRef.current = false;
      window.clearTimeout(timerRef.current);
      window.clearInterval(intervalloRef.current);
      flussoRef.current?.getTracks().forEach((traccia) => traccia.stop());
      if (registratoreRef.current?.state === 'recording') {
        registratoreRef.current.stop();
      }
    };
  }, []);

  function aggiornaCampo(evento) {
    const { name, value } = evento.target;
    setDati((precedenti) => ({ ...precedenti, [name]: value }));
    setErroriCampi((precedenti) => {
      if (!precedenti[name]) return precedenti;
      const aggiornati = { ...precedenti };
      delete aggiornati[name];
      return aggiornati;
    });
  }

  function mostraErroreRegistrazione(messaggio) {
    setErroreIA(messaggio);
    setRegistrazioneInCorso(false);
    flussoRef.current?.getTracks().forEach((traccia) => traccia.stop());
    flussoRef.current = null;
  }

  async function elaboraAudio(blob, durata) {
    if (blob.size === 0) {
      mostraErroreRegistrazione('La registrazione è vuota. Riprova oppure compila il modulo manualmente.');
      return;
    }
    setElaborazioneInCorso(true);
    setErroreIA('');
    try {
      const riepilogo = await elaboraRichiestaConIA(blob, durata);
      if (attivoRef.current) {
        setDati({
          ...riepilogo,
          dataRitiro: formatoDataModulo(riepilogo.dataRitiro),
          dataConsegna: formatoDataModulo(riepilogo.dataConsegna),
        });
        setRiepilogoIA(true);
        setModalita('riepilogo');
      }
    } catch (erroreElaborazione) {
      if (!attivoRef.current) {
        return;
      }
      if (erroreElaborazione?.status === 422) {
        setErroreIA('Non sono riuscito a riconoscere tutti i dati. Registra di nuovo o compila il modulo manualmente.');
      } else if (erroreElaborazione?.status === 503) {
        setErroreIA('Il servizio vocale non è disponibile. Compila il modulo manualmente.');
      } else if (erroreElaborazione?.status === 400) {
        setErroreIA('La registrazione non è valida o supera i 120 secondi. Riprova o compila il modulo manualmente.');
      } else if (erroreElaborazione?.status === 403) {
        setErroreIA('Non sei autorizzato a elaborare una richiesta.');
      } else if (erroreElaborazione instanceof TypeError) {
        setErroreIA('Errore di rete durante l’elaborazione. Riprova o compila il modulo manualmente.');
      } else {
        setErroreIA('Non è stato possibile elaborare la registrazione. Riprova o compila il modulo manualmente.');
      }
    } finally {
      if (attivoRef.current) {
        setElaborazioneInCorso(false);
      }
    }
  }

  async function avviaRegistrazione() {
    setErroreIA('');
    if (!navigator.mediaDevices?.getUserMedia || typeof MediaRecorder === 'undefined') {
      setErroreIA('La registrazione vocale non è supportata da questo browser. Puoi procedere con il modulo manuale.');
      return;
    }
    try {
      const flusso = await navigator.mediaDevices.getUserMedia({ audio: true });
      if (!attivoRef.current) {
        flusso.getTracks().forEach((traccia) => traccia.stop());
        return;
      }
      flussoRef.current = flusso;
      const tipoSupportato = TIPI_AUDIO.find((tipo) => MediaRecorder.isTypeSupported(tipo));
      const registratore = tipoSupportato
        ? new MediaRecorder(flusso, { mimeType: tipoSupportato })
        : new MediaRecorder(flusso);
      partiAudioRef.current = [];
      registratoreRef.current = registratore;
      inizioRegistrazioneRef.current = Date.now();
      registratore.ondataavailable = (evento) => {
        if (evento.data.size > 0) {
          partiAudioRef.current.push(evento.data);
        }
      };
      registratore.onstop = () => {
        window.clearTimeout(timerRef.current);
        window.clearInterval(intervalloRef.current);
        flussoRef.current?.getTracks().forEach((traccia) => traccia.stop());
        flussoRef.current = null;
        if (!attivoRef.current) {
          return;
        }
        setRegistrazioneInCorso(false);
        const durata = Math.ceil((Date.now() - inizioRegistrazioneRef.current) / 1000);
        const blob = new Blob(partiAudioRef.current, { type: registratore.mimeType || 'audio/webm' });
        void elaboraAudio(blob, Math.min(durata, DURATA_MASSIMA_SECONDI));
      };
      registratore.start();
      setSecondiRegistrazione(0);
      setRegistrazioneInCorso(true);
      intervalloRef.current = window.setInterval(() => {
        setSecondiRegistrazione(Math.floor((Date.now() - inizioRegistrazioneRef.current) / 1000));
      }, 1000);
      timerRef.current = window.setTimeout(() => {
        if (registratore.state === 'recording') {
          registratore.stop();
        }
      }, DURATA_MASSIMA_SECONDI * 1000);
    } catch {
      if (attivoRef.current) {
        mostraErroreRegistrazione('Impossibile accedere al microfono. Abilita il permesso oppure compila il modulo manualmente.');
      }
    }
  }

  function fermaRegistrazione() {
    if (registratoreRef.current?.state === 'recording') {
      registratoreRef.current.stop();
    }
  }

  function passaAllaCompilazioneManuale() {
    setRiepilogoIA(false);
    setModalita('manuale');
    setErrore('');
    setErroriCampi({});
  }

  async function gestisciConferma(evento) {
    evento.preventDefault();
    setErrore('');

    const nuoviErrori = validaCampiModulo(dati);
    setErroriCampi(nuoviErrori);

    if (Object.keys(nuoviErrori).length > 0) {
      const campiMancanti = Object.entries(nuoviErrori).some(
        ([campo]) => !String(dati[campo] || '').trim(),
      );
      if (campiMancanti) {
        setErrore('Compila tutti i campi obbligatori.');
      } else {
        setErrore(Object.values(nuoviErrori)[0]);
      }
      const primoCampo = Object.keys(nuoviErrori)[0];
      document.getElementById(primoCampo)?.focus?.();
      return;
    }

    setInvioInCorso(true);
    try {
      const risultato = await creaRichiesta({
        ...dati,
        dataRitiro: formatoDataApi(dati.dataRitiro),
        dataConsegna: formatoDataApi(dati.dataConsegna),
      });
      onCreata(risultato);
    } catch (erroreInvio) {
      if (erroreInvio instanceof TypeError) {
        setErrore('Errore di rete durante l’invio. Controlla la connessione e riprova.');
      } else if (erroreInvio?.status === 400) {
        const dettaglio = erroreInvio?.data?.messaggio
          || erroreInvio?.data?.message
          || erroreInvio?.message;
        const testo = String(dettaglio || '').toLowerCase();
        if (testo.includes('consegna') && testo.includes('luogo')) {
          setErroriCampi((precedenti) => ({
            ...precedenti,
            luogoConsegna: 'Indirizzo di consegna non valido: usa il formato "Via/Piazza numero, Città" (es. Via Verdi 15, Salerno).',
          }));
        } else if (testo.includes('ritiro') && testo.includes('luogo')) {
          setErroriCampi((precedenti) => ({
            ...precedenti,
            luogoRitiro: 'Indirizzo di ritiro non valido: usa il formato "Via/Piazza numero, Città" (es. Via Roma 20, Salerno).',
          }));
        }
        setErrore(
          dettaglio
            ? `Dati non validi: ${dettaglio}`
            : 'I dati inseriti non sono validi. Controlla i campi del modulo.',
        );
      } else if (erroreInvio?.status === 403) {
        setErrore('Non sei autorizzato a creare richieste.');
      } else {
        setErrore('Non è stato possibile creare la richiesta. Riprova.');
      }
    } finally {
      setInvioInCorso(false);
    }
  }

  const secondiRimanenti = Math.max(0, DURATA_MASSIMA_SECONDI - secondiRegistrazione);

  return (
    <section className="pannello-richiesta bacheca-richieste" aria-labelledby="titolo-nuova-richiesta">
      <header className="bacheca-intestazione">
        <div className="bacheca-barra-titolo">
          {onAnnulla && (
            <button
              type="button"
              className="bacheca-pulsante-indietro"
              aria-label="Torna alla Dashboard"
              onClick={onAnnulla}
              disabled={elaborazioneInCorso || registrazioneInCorso || invioInCorso}
            >
              <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                <path d="M15 18l-6-6 6-6" />
              </svg>
            </button>
          )}
          <h1 id="titolo-nuova-richiesta">
            {modalita === 'voce' ? 'Richiesta a voce' : 'Nuova Richiesta'}
          </h1>
        </div>
      </header>
      {modalita === 'voce' && (
        <div className="registrazione-richiesta registrazione-richiesta--mobile" aria-labelledby="titolo-registrazione">
          <div className="registrazione-testo-intro">
            <h2 id="titolo-registrazione">Ti ascoltiamo...</h2>
            <p className="bacheca-sottotitolo">Parla in modo naturale, ad esempio:</p>
          </div>
          <blockquote className="registrazione-esempio">
            “Ho bisogno che qualcuno ritiri la spesa in Via Roma...”
          </blockquote>
          <div className={`registrazione-visual${registrazioneInCorso ? ' registrazione-visual--attiva' : ''}`} aria-hidden="true">
            <div className="registrazione-cerchio-esterno">
              <div className="registrazione-cerchio-medio">
                <div className="registrazione-cerchio-microfono">
                  <svg viewBox="0 0 24 24" width="38" height="38" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                    <rect x="9" y="3" width="6" height="11" rx="3" fill="currentColor" stroke="none" />
                    <path d="M5 11a7 7 0 0 0 14 0" />
                    <line x1="12" y1="18" x2="12" y2="21" />
                    <line x1="8" y1="21" x2="16" y2="21" />
                  </svg>
                </div>
              </div>
            </div>
          </div>
          {erroreIA && <p className="messaggio-errore" role="alert">{erroreIA}</p>}
          {elaborazioneInCorso && <p className="registrazione-stato" role="status">Elaborazione della registrazione in corso…</p>}
          {registrazioneInCorso && (
            <p className="registrazione-timer" role="status" aria-live="polite">
              Tempo rimanente: {secondiRimanenti} secondi
            </p>
          )}
          <div className="bacheca-azioni bacheca-azioni--priorita-positiva">
            <button className="pulsante-secondario" type="button" onClick={onAnnulla} disabled={elaborazioneInCorso || registrazioneInCorso}>
              Annulla
            </button>
            {!registrazioneInCorso && (
              <button className="pulsante-primario bacheca-pulsante-con-icona" type="button" onClick={avviaRegistrazione} disabled={elaborazioneInCorso}>
                <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                  <rect x="9" y="3" width="6" height="11" rx="3" />
                  <path d="M5 11a7 7 0 0 0 14 0" />
                  <line x1="12" y1="18" x2="12" y2="21" />
                </svg>
                {erroreIA.includes('microfono') ? 'Riprova con il microfono' : 'Avvia registrazione'}
              </button>
            )}
            {registrazioneInCorso && (
              <button className="pulsante-primario" type="button" onClick={fermaRegistrazione}>
                Ferma e continua
              </button>
            )}
          </div>
          <button className="pulsante-annulla-testo" type="button" onClick={passaAllaCompilazioneManuale} disabled={elaborazioneInCorso || registrazioneInCorso}>
            Compila manualmente
          </button>
        </div>
      )}
      {(modalita === 'manuale' || riepilogoIA) && (
        <form className="modulo-richiesta modulo-richiesta--mobile" onSubmit={gestisciConferma} noValidate>
          {!riepilogoIA && (
            <button
              className="solo-lettori-schermo"
              type="button"
              onClick={() => setModalita('voce')}
            >
              Inserisci con la voce
            </button>
          )}
          {riepilogoIA && (
            <div className="bacheca-scheda-dettaglio">
              <h2>Riepilogo della richiesta vocale</h2>
              <p className="bacheca-sottotitolo">Controlla e modifica i campi, quindi conferma per salvare la richiesta.</p>
              {erroreIA && <p className="messaggio-errore" role="alert">{erroreIA}</p>}
            </div>
          )}
          <div className="modulo-richiesta-campo">
            <label htmlFor="tipologiaCommissione">Tipologia commissione *</label>
            <select
              id="tipologiaCommissione"
              name="tipologiaCommissione"
              value={dati.tipologiaCommissione}
              onChange={aggiornaCampo}
              aria-invalid={Boolean(erroriCampi.tipologiaCommissione)}
              aria-describedby={erroriCampi.tipologiaCommissione ? 'errore-tipologiaCommissione' : undefined}
              required
            >
              <option value="">Seleziona (es. Ritiro spesa)</option>
              {TIPOLOGIE.map((tipologia) => <option key={tipologia} value={tipologia}>{tipologia}</option>)}
            </select>
            {erroriCampi.tipologiaCommissione && (
              <p className="modulo-richiesta-errore-campo" id="errore-tipologiaCommissione">
                {erroriCampi.tipologiaCommissione}
              </p>
            )}
          </div>

          <div className="modulo-richiesta-campo">
            <label htmlFor="descrizione">Descrizione *</label>
            <textarea
              id="descrizione"
              name="descrizione"
              value={dati.descrizione}
              onChange={aggiornaCampo}
              minLength="10"
              maxLength="1025"
              placeholder="Scrivi qui i dettagli della richiesta..."
              aria-invalid={Boolean(erroriCampi.descrizione)}
              aria-describedby={erroriCampi.descrizione ? 'errore-descrizione' : undefined}
              required
            />
            {erroriCampi.descrizione && (
              <p className="modulo-richiesta-errore-campo" id="errore-descrizione">
                {erroriCampi.descrizione}
              </p>
            )}
          </div>

          <div className="modulo-richiesta-campo">
            <label htmlFor="luogoRitiro">Luogo di ritiro *</label>
            <input
              id="luogoRitiro"
              name="luogoRitiro"
              value={dati.luogoRitiro}
              onChange={aggiornaCampo}
              maxLength="255"
              placeholder="es. Via Bianchi 18, Salerno"
              aria-invalid={Boolean(erroriCampi.luogoRitiro)}
              aria-describedby={erroriCampi.luogoRitiro ? 'errore-luogoRitiro' : undefined}
              required
            />
            {erroriCampi.luogoRitiro && (
              <p className="modulo-richiesta-errore-campo" id="errore-luogoRitiro">
                {erroriCampi.luogoRitiro}
              </p>
            )}
          </div>

          <div className="modulo-richiesta-campo">
            <label htmlFor="luogoConsegna">Luogo di consegna *</label>
            <input
              id="luogoConsegna"
              name="luogoConsegna"
              value={dati.luogoConsegna}
              onChange={aggiornaCampo}
              maxLength="255"
              placeholder="es. Via Verdi 15, Salerno"
              aria-invalid={Boolean(erroriCampi.luogoConsegna)}
              aria-describedby={erroriCampi.luogoConsegna ? 'errore-luogoConsegna' : undefined}
              required
            />
            {erroriCampi.luogoConsegna && (
              <p className="modulo-richiesta-errore-campo" id="errore-luogoConsegna">
                {erroriCampi.luogoConsegna}
              </p>
            )}
          </div>

          <fieldset className="modulo-richiesta-gruppo">
            <legend>Data e orario ritiro *</legend>
            <div className="modulo-richiesta-coppia">
              <input
                id="dataRitiro"
                name="dataRitiro"
                aria-label="Data Ritiro"
                value={dati.dataRitiro}
                onChange={aggiornaCampo}
                type="date"
                aria-invalid={Boolean(erroriCampi.dataRitiro)}
                aria-describedby={erroriCampi.dataRitiro ? 'errore-dataRitiro' : undefined}
                required
              />
              <select
                id="fasciaOrariaRitiro"
                name="fasciaOrariaRitiro"
                aria-label="Fascia oraria ritiro"
                value={dati.fasciaOrariaRitiro}
                onChange={aggiornaCampo}
                aria-invalid={Boolean(erroriCampi.fasciaOrariaRitiro)}
                aria-describedby={erroriCampi.fasciaOrariaRitiro ? 'errore-fasciaOrariaRitiro' : undefined}
                required
              >
                <option value="">Fascia oraria</option>
                {FASCE.map((fascia) => <option key={fascia} value={fascia}>{fascia}</option>)}
              </select>
            </div>
            {erroriCampi.dataRitiro && (
              <p className="modulo-richiesta-errore-campo" id="errore-dataRitiro">
                {erroriCampi.dataRitiro}
              </p>
            )}
            {erroriCampi.fasciaOrariaRitiro && (
              <p className="modulo-richiesta-errore-campo" id="errore-fasciaOrariaRitiro">
                {erroriCampi.fasciaOrariaRitiro}
              </p>
            )}
          </fieldset>

          <fieldset className="modulo-richiesta-gruppo">
            <legend>Data e orario consegna *</legend>
            <div className="modulo-richiesta-coppia">
              <input
                id="dataConsegna"
                name="dataConsegna"
                aria-label="Data Consegna"
                value={dati.dataConsegna}
                onChange={aggiornaCampo}
                type="date"
                aria-invalid={Boolean(erroriCampi.dataConsegna)}
                aria-describedby={erroriCampi.dataConsegna ? 'errore-dataConsegna' : undefined}
                required
              />
              <select
                id="fasciaOrariaConsegna"
                name="fasciaOrariaConsegna"
                aria-label="Fascia oraria consegna"
                value={dati.fasciaOrariaConsegna}
                onChange={aggiornaCampo}
                aria-invalid={Boolean(erroriCampi.fasciaOrariaConsegna)}
                aria-describedby={erroriCampi.fasciaOrariaConsegna ? 'errore-fasciaOrariaConsegna' : undefined}
                required
              >
                <option value="">Fascia oraria</option>
                {FASCE.map((fascia) => <option key={fascia} value={fascia}>{fascia}</option>)}
              </select>
            </div>
            {erroriCampi.dataConsegna && (
              <p className="modulo-richiesta-errore-campo" id="errore-dataConsegna">
                {erroriCampi.dataConsegna}
              </p>
            )}
            {erroriCampi.fasciaOrariaConsegna && (
              <p className="modulo-richiesta-errore-campo" id="errore-fasciaOrariaConsegna">
                {erroriCampi.fasciaOrariaConsegna}
              </p>
            )}
          </fieldset>

          {errore && <p className="messaggio-errore" role="alert">{errore}</p>}
          {riepilogoIA && (
            <button
              className="pulsante-secondario bacheca-pulsante-pieno"
              type="button"
              onClick={() => {
                setRiepilogoIA(false);
                setModalita('voce');
                setDati(VALORI_INIZIALI);
                setErroreIA('');
              }}
              disabled={invioInCorso}
            >
              Registra di nuovo
            </button>
          )}
          <div className="bacheca-azioni bacheca-azioni--priorita-positiva">
            <button className="pulsante-secondario" type="button" onClick={onAnnulla} disabled={invioInCorso}>Annulla</button>
            <button className="pulsante-primario bacheca-pulsante-con-icona" type="submit" disabled={invioInCorso}>
              {!invioInCorso && (
                <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                  <polyline points="20 6 9 17 4 12" />
                </svg>
              )}
              {invioInCorso ? 'Invio in corso…' : 'Conferma richiesta'}
            </button>
          </div>
        </form>
      )}
    </section>
  );
}

export default NuovaRichiesta;
