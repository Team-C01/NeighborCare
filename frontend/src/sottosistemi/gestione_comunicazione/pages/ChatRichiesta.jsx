import { useEffect, useLayoutEffect, useRef, useState } from 'react';
import {
  inviaMessaggio,
  ottieniChat,
} from '../services/chatService.js';
import { inizialiPersona } from '../../../utilities/iniziali.js';
import './chat-richiesta.css';

function messaggioErrore(errore, azione) {
  if (errore?.status === 401) {
    return 'Sessione non disponibile. Accedi di nuovo per continuare.';
  }
  if (errore?.status === 403 || errore?.status === 404) {
    return 'Non sei autorizzato a consultare questa chat.';
  }
  if (errore?.status === 409) {
    return 'La chat non è disponibile per questa richiesta.';
  }
  if (errore?.status === 400) {
    return 'Il messaggio deve contenere da 1 a 255 caratteri e non può essere composto da soli spazi.';
  }
  if (errore instanceof TypeError) {
    return `Errore di rete durante ${azione}. Il testo digitato è conservato; controlla la connessione e riprova.`;
  }
  return `Non è stato possibile ${azione}. Riprova.`;
}

function dataOra(valore) {
  if (!valore) return '';
  const data = new Date(valore);
  return Number.isNaN(data.getTime())
    ? valore
    : data.toLocaleString('it-IT', { dateStyle: 'short', timeStyle: 'short' });
}

function ChatRichiesta({
  idRichiesta,
  codiceRichiesta,
  nomeInterlocutore,
  cognomeInterlocutore,
  nomeNeighbor,
  cognomeNeighbor,
  nomeBeneficiario,
  cognomeBeneficiario,
  fallbackInterlocutore = 'Interlocutore',
  fallbackIniziali = null,
  bozzaIniziale = '',
  onBozzaChange,
  onChiudi,
}) {
  const [conversazione, setConversazione] = useState(null);
  const [messaggi, setMessaggi] = useState([]);
  const [bozza, setBozza] = useState(bozzaIniziale);
  const [caricamento, setCaricamento] = useState(true);
  const [caricata, setCaricata] = useState(false);
  const [invioInCorso, setInvioInCorso] = useState(false);
  const [errore, setErrore] = useState('');
  const [erroreAggiornamento, setErroreAggiornamento] = useState('');
  const [erroreInvio, setErroreInvio] = useState('');
  const [feedback, setFeedback] = useState('');
  const [feedbackInUscita, setFeedbackInUscita] = useState(false);
  const [tentativo, setTentativo] = useState(0);
  const textareaRef = useRef(null);
  const listaMessaggiRef = useRef(null);
  const [richiestaScroll, setRichiestaScroll] = useState(0);
  const nomeCompletoInterlocutore = [
    nomeInterlocutore ?? nomeNeighbor ?? nomeBeneficiario,
    cognomeInterlocutore ?? cognomeNeighbor ?? cognomeBeneficiario,
  ]
    .filter((parte) => typeof parte === 'string' && parte.trim())
    .map((parte) => parte.trim())
    .join(' ') || fallbackInterlocutore;
  const inizialiInterlocutore = fallbackIniziali
    ?? inizialiPersona(
      nomeInterlocutore ?? nomeNeighbor ?? nomeBeneficiario,
      cognomeInterlocutore ?? cognomeNeighbor ?? cognomeBeneficiario,
      'I',
    );

  useEffect(() => {
    let attivo = true;
    setCaricamento(true);
    setErrore('');
    ottieniChat(idRichiesta)
      .then((risultato) => {
        if (attivo) {
          setConversazione(risultato);
          setMessaggi(risultato.messaggi);
          setCaricata(true);
          setRichiestaScroll((precedente) => precedente + 1);
        }
      })
      .catch((erroreCaricamento) => {
        if (attivo) setErrore(messaggioErrore(erroreCaricamento, 'caricare la chat'));
      })
      .finally(() => {
        if (attivo) setCaricamento(false);
      });
    return () => {
      attivo = false;
    };
  }, [idRichiesta, tentativo]);

  useEffect(() => {
    if (!caricata) return undefined;
    let attivo = true;
    const timer = window.setInterval(() => {
      ottieniChat(idRichiesta)
        .then((risultato) => {
          if (attivo) {
            setConversazione(risultato);
            setMessaggi(risultato.messaggi);
            setErroreAggiornamento('');
          }
        })
        .catch((erroreAggiornamento) => {
          if (attivo) {
            setErroreAggiornamento(messaggioErrore(erroreAggiornamento, 'aggiornare la chat'));
          }
        });
    }, 5000);
    return () => {
      attivo = false;
      window.clearInterval(timer);
    };
  }, [idRichiesta, caricata]);

  useEffect(() => {
    const textarea = textareaRef.current;
    if (!textarea) return;

    textarea.style.height = 'auto';
    textarea.style.height = `${textarea.scrollHeight}px`;
  }, [bozza]);

  useEffect(() => {
    if (!feedback) return undefined;
    const timerUscita = window.setTimeout(() => setFeedbackInUscita(true), 4800);
    const timerRimozione = window.setTimeout(() => setFeedback(''), 5000);
    return () => {
      window.clearTimeout(timerUscita);
      window.clearTimeout(timerRimozione);
    };
  }, [feedback]);

  useLayoutEffect(() => {
    if (richiestaScroll === 0) return;
    const listaMessaggi = listaMessaggiRef.current;
    if (listaMessaggi) {
      listaMessaggi.scrollTop = listaMessaggi.scrollHeight;
    }
  }, [richiestaScroll]);

  function aggiornaBozza(valore) {
    setBozza(valore);
    onBozzaChange?.(valore);
    setFeedbackInUscita(false);
    setFeedback('');
  }

  async function gestisciInvio(evento) {
    evento.preventDefault();
    if (!bozza.trim() || bozza.length > 255 || invioInCorso) return;

    setInvioInCorso(true);
    setErroreInvio('');
    setFeedbackInUscita(false);
    setFeedback('');
    try {
      const nuovoMessaggio = await inviaMessaggio(idRichiesta, bozza);
      setMessaggi((precedenti) => [...precedenti, nuovoMessaggio]);
      setRichiestaScroll((precedente) => precedente + 1);
      aggiornaBozza('');
      setFeedbackInUscita(false);
      setFeedback('Messaggio inviato.');
    } catch (erroreInvio) {
      setErroreInvio(messaggioErrore(erroreInvio, 'inviare il messaggio'));
    } finally {
      setInvioInCorso(false);
    }
  }

  return (
    <section className="chat-richiesta" aria-labelledby="titolo-chat-richiesta">
      <header className="chat-intestazione">
        <div className="chat-intestazione-beneficiario">
          <span className="chat-avatar-beneficiario" aria-hidden="true">
            {inizialiInterlocutore}
          </span>
          <div className="chat-dati-beneficiario">
            <h1 id="titolo-chat-richiesta">{nomeCompletoInterlocutore}</h1>
            <p className="chat-codice-richiesta">{codiceRichiesta}</p>
          </div>
        </div>
        <button
          className="pulsante-secondario chat-pulsante-indietro"
          type="button"
          aria-label="Torna alla richiesta"
          title="Torna alla richiesta"
          onClick={onChiudi}
        >
          <svg
            viewBox="0 0 24 24"
            width="20"
            height="20"
            fill="none"
            stroke="currentColor"
            strokeWidth="2"
            strokeLinecap="round"
            strokeLinejoin="round"
            aria-hidden="true"
          >
            <path d="m15 18-6-6 6-6" />
          </svg>
          <span className="chat-visivamente-nascosto">Torna alla richiesta</span>
        </button>
      </header>

      {feedback && (
        <p
          className={`messaggio-successo${feedbackInUscita ? ' messaggio-successo--in-uscita' : ''}`}
          role="status"
        >
          {feedback}
        </p>
      )}
      {errore && (
        <div className="chat-feedback" role="alert">
          <p>{errore}</p>
          {!caricata && (
            <button
              className="pulsante-secondario"
              type="button"
              disabled={caricamento}
              onClick={() => setTentativo((precedente) => precedente + 1)}
            >
              Riprova
            </button>
          )}
        </div>
      )}
      {erroreAggiornamento && (
        <p className="chat-feedback" role="alert">{erroreAggiornamento}</p>
      )}
      {erroreInvio && (
        <p className="chat-feedback" role="alert">{erroreInvio}</p>
      )}
      {caricamento && <p role="status">Caricamento della chat…</p>}
      {conversazione?.solaLettura && (
        <p className="chat-sola-lettura" role="status">
          Questa chat è disponibile solo per la consultazione.
        </p>
      )}

      <ol
        ref={listaMessaggiRef}
        className="chat-messaggi"
        aria-label="Messaggi della chat"
        aria-live="polite"
      >
        {messaggi.map((messaggio) => {
          const dataVisualizzata = dataOra(messaggio.dataOra);
          return (
            <li
              className={messaggio.mio ? 'chat-messaggio chat-messaggio-proprio' : 'chat-messaggio'}
              key={messaggio.idMessaggio}
            >
              <div className="chat-messaggio-contenuto">
                <p>{messaggio.testo}</p>
                {dataVisualizzata && (
                  <span className="chat-messaggio-data">{dataVisualizzata}</span>
                )}
              </div>
            </li>
          );
        })}
        {!caricamento && caricata && messaggi.length === 0 && (
          <li className="chat-vuota">Non ci sono ancora messaggi.</li>
        )}
      </ol>

      {conversazione && !conversazione.solaLettura && (
        <form className="chat-compositore" onSubmit={gestisciInvio}>
          <label className="chat-visivamente-nascosto" htmlFor="testo-messaggio">
            Messaggio
          </label>
          <div className="chat-compositore-riga">
            <div className="chat-compositore-campo">
              <p id="conteggio-messaggio" className="chat-conteggio">
                {bozza.length}/255 caratteri
              </p>
              <textarea
                ref={textareaRef}
                id="testo-messaggio"
                value={bozza}
                maxLength={255}
                rows={1}
                onChange={(evento) => aggiornaBozza(evento.target.value)}
                aria-describedby="conteggio-messaggio"
              />
            </div>
            <div className="chat-azioni">
              <button
                className="pulsante-primario chat-pulsante-invia"
                type="submit"
                disabled={!bozza.trim() || bozza.length > 255 || invioInCorso}
                aria-label={invioInCorso ? 'Invio in corso' : erroreInvio && bozza ? 'Riprova invio' : 'Invia'}
                title={invioInCorso ? 'Invio in corso' : erroreInvio && bozza ? 'Riprova invio' : 'Invia'}
              >
                <svg
                  viewBox="0 0 24 24"
                  width="20"
                  height="20"
                  fill="none"
                  stroke="currentColor"
                  strokeWidth="1.8"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  aria-hidden="true"
                >
                  <path d="m22 2-7 20-4-9-9-4 20-7Z" />
                  <path d="M22 2 11 13" />
                </svg>
                <span className="chat-visivamente-nascosto">
                  {invioInCorso ? 'Invio in corso…' : erroreInvio && bozza ? 'Riprova invio' : 'Invia'}
                </span>
              </button>
            </div>
          </div>
        </form>
      )}
    </section>
  );
}

export default ChatRichiesta;
