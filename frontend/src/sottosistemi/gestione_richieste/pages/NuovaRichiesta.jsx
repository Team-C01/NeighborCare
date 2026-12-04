import { useEffect, useRef, useState } from 'react';
import { creaRichiesta, elaboraRichiestaConIA } from '../services/richiestaService.js';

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

function NuovaRichiesta({ onAnnulla, onCreata }) {
  const [dati, setDati] = useState(VALORI_INIZIALI);
  const [errore, setErrore] = useState('');
  const [erroreIA, setErroreIA] = useState('');
  const [invioInCorso, setInvioInCorso] = useState(false);
  const [elaborazioneInCorso, setElaborazioneInCorso] = useState(false);
  const [registrazioneInCorso, setRegistrazioneInCorso] = useState(false);
  const [secondiRegistrazione, setSecondiRegistrazione] = useState(0);
  const [modalita, setModalita] = useState('manuale');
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
  }

  async function gestisciConferma(evento) {
    evento.preventDefault();
    setErrore('');

    const obbligatori = Object.values(dati).every((valore) => String(valore).trim());
    if (!obbligatori) {
      setErrore('Compila tutti i campi obbligatori.');
      return;
    }
    if (dati.descrizione.trim().length < 10 || dati.descrizione.trim().length > 1025) {
      setErrore('La descrizione deve contenere da 10 a 1025 caratteri.');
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
        setErrore('I dati inseriti non sono validi. Controlla il modulo.');
      } else if (erroreInvio?.status === 403) {
        setErrore('Non sei autorizzato a creare richieste.');
      } else {
        setErrore('Non è stato possibile creare la richiesta. Riprova.');
      }
    } finally {
      setInvioInCorso(false);
    }
  }

  return (
    <section className="pannello-richiesta" aria-labelledby="titolo-nuova-richiesta">
      <h1 id="titolo-nuova-richiesta">Crea nuova richiesta</h1>
      {modalita === 'voce' && (
        <div className="registrazione-richiesta" aria-labelledby="titolo-registrazione">
          <h2 id="titolo-registrazione">Inserimento vocale</h2>
          <p>Descrivi la commissione e i relativi luoghi, date e fasce orarie. La registrazione si interrompe automaticamente dopo 120 secondi.</p>
          {erroreIA && <p className="messaggio-errore" role="alert">{erroreIA}</p>}
          {elaborazioneInCorso && <p role="status">Elaborazione della registrazione in corso…</p>}
          {registrazioneInCorso && (
            <p role="status" aria-live="polite">
              Registrazione in corso: {secondiRegistrazione} di {DURATA_MASSIMA_SECONDI} secondi.
            </p>
          )}
          <div className="azioni-richiesta">
            {!registrazioneInCorso && (
              <button className="pulsante-primario" type="button" onClick={avviaRegistrazione} disabled={elaborazioneInCorso}>
                {erroreIA.includes('microfono') ? 'Riprova con il microfono' : 'Avvia registrazione'}
              </button>
            )}
            {registrazioneInCorso && (
              <button className="pulsante-primario" type="button" onClick={fermaRegistrazione}>
                Ferma e continua
              </button>
            )}
            <button className="pulsante-secondario" type="button" onClick={passaAllaCompilazioneManuale} disabled={elaborazioneInCorso || registrazioneInCorso}>
              Compila manualmente
            </button>
            <button className="pulsante-secondario" type="button" onClick={onAnnulla} disabled={elaborazioneInCorso || registrazioneInCorso}>
              Annulla
            </button>
          </div>
        </div>
      )}
      {(modalita === 'manuale' || riepilogoIA) && (
        <form className="modulo-richiesta" onSubmit={gestisciConferma} noValidate>
          {riepilogoIA && (
            <>
              <h2>Riepilogo della richiesta vocale</h2>
              <p>Controlla e modifica i campi, quindi conferma per salvare la richiesta.</p>
              {erroreIA && <p className="messaggio-errore" role="alert">{erroreIA}</p>}
            </>
          )}
          <label htmlFor="tipologiaCommissione">Tipologia</label>
          <select id="tipologiaCommissione" name="tipologiaCommissione" value={dati.tipologiaCommissione} onChange={aggiornaCampo} required>
            <option value="">Seleziona una tipologia</option>
            {TIPOLOGIE.map((tipologia) => <option key={tipologia} value={tipologia}>{tipologia}</option>)}
          </select>

          <label htmlFor="descrizione">Descrizione</label>
          <textarea id="descrizione" name="descrizione" value={dati.descrizione} onChange={aggiornaCampo} minLength="10" maxLength="1025" required />

          <label htmlFor="luogoRitiro">Luogo di Ritiro</label>
          <input id="luogoRitiro" name="luogoRitiro" value={dati.luogoRitiro} onChange={aggiornaCampo} maxLength="255" placeholder="Via Roma 20, Salerno" required />

          <label htmlFor="luogoConsegna">Luogo di Consegna</label>
          <input id="luogoConsegna" name="luogoConsegna" value={dati.luogoConsegna} onChange={aggiornaCampo} maxLength="255" placeholder="Via Verdi 15, Salerno" required />

          <label htmlFor="dataRitiro">Data Ritiro</label>
          <input id="dataRitiro" name="dataRitiro" value={dati.dataRitiro} onChange={aggiornaCampo} type="date" required />

          <label htmlFor="dataConsegna">Data Consegna</label>
          <input id="dataConsegna" name="dataConsegna" value={dati.dataConsegna} onChange={aggiornaCampo} type="date" required />

          <label htmlFor="fasciaOrariaRitiro">Fascia oraria ritiro</label>
          <select id="fasciaOrariaRitiro" name="fasciaOrariaRitiro" value={dati.fasciaOrariaRitiro} onChange={aggiornaCampo} required>
            <option value="">Seleziona una fascia</option>
            {FASCE.map((fascia) => <option key={fascia} value={fascia}>{fascia}</option>)}
          </select>

          <label htmlFor="fasciaOrariaConsegna">Fascia oraria consegna</label>
          <select id="fasciaOrariaConsegna" name="fasciaOrariaConsegna" value={dati.fasciaOrariaConsegna} onChange={aggiornaCampo} required>
            <option value="">Seleziona una fascia</option>
            {FASCE.map((fascia) => <option key={fascia} value={fascia}>{fascia}</option>)}
          </select>

          {errore && <p className="messaggio-errore" role="alert">{errore}</p>}
          <div className="azioni-richiesta">
            {riepilogoIA && (
              <button className="pulsante-secondario" type="button" onClick={() => {
                setRiepilogoIA(false);
                setModalita('voce');
                setDati(VALORI_INIZIALI);
                setErroreIA('');
              }} disabled={invioInCorso}>
                Registra di nuovo
              </button>
            )}
            {modalita === 'manuale' && (
              <button className="pulsante-secondario" type="button" onClick={() => {
                setModalita('voce');
                setErroreIA('');
              }} disabled={invioInCorso}>
                Inserisci con la voce
              </button>
            )}
            <button className="pulsante-secondario" type="button" onClick={onAnnulla} disabled={invioInCorso}>Annulla</button>
            <button className="pulsante-primario" type="submit" disabled={invioInCorso}>
              {invioInCorso ? 'Invio in corso…' : 'Conferma richiesta'}
            </button>
          </div>
        </form>
      )}
    </section>
  );
}

export default NuovaRichiesta;
