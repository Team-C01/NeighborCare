import { useEffect, useState } from 'react';
import {
  inviaMessaggio,
  ottieniChat,
} from '../services/chatService.js';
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
  const [tentativo, setTentativo] = useState(0);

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

  function aggiornaBozza(valore) {
    setBozza(valore);
    onBozzaChange?.(valore);
    setFeedback('');
  }

  async function gestisciInvio(evento) {
    evento.preventDefault();
    if (!bozza.trim() || bozza.length > 255 || invioInCorso) return;

    setInvioInCorso(true);
    setErroreInvio('');
    setFeedback('');
    try {
      const nuovoMessaggio = await inviaMessaggio(idRichiesta, bozza);
      setMessaggi((precedenti) => [...precedenti, nuovoMessaggio]);
      aggiornaBozza('');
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
        <div>
          <p className="etichetta">Chat della richiesta</p>
          <h1 id="titolo-chat-richiesta">{codiceRichiesta}</h1>
        </div>
        <button className="pulsante-secondario" type="button" onClick={onChiudi}>
          Torna alla richiesta
        </button>
      </header>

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

      <ol className="chat-messaggi" aria-label="Messaggi della chat" aria-live="polite">
        {messaggi.map((messaggio) => (
          <li
            className={messaggio.mio ? 'chat-messaggio chat-messaggio-proprio' : 'chat-messaggio'}
            key={messaggio.idMessaggio}
          >
            <p>{messaggio.testo}</p>
            <span>{messaggio.mio ? 'Tu' : 'Altro partecipante'} · {dataOra(messaggio.dataOra)}</span>
          </li>
        ))}
        {!caricamento && caricata && messaggi.length === 0 && (
          <li className="chat-vuota">Non ci sono ancora messaggi.</li>
        )}
      </ol>

      {conversazione && !conversazione.solaLettura && (
        <form className="chat-compositore" onSubmit={gestisciInvio}>
          <label htmlFor="testo-messaggio">Messaggio</label>
          <textarea
            id="testo-messaggio"
            value={bozza}
            maxLength={255}
            rows={3}
            onChange={(evento) => aggiornaBozza(evento.target.value)}
            aria-describedby="conteggio-messaggio"
          />
          <p id="conteggio-messaggio" className="chat-conteggio">
            {bozza.length}/255 caratteri
          </p>
          <div className="chat-azioni">
            {feedback && <p role="status">{feedback}</p>}
            <button
              className="pulsante-primario"
              type="submit"
              disabled={!bozza.trim() || bozza.length > 255 || invioInCorso}
            >
              {invioInCorso ? 'Invio in corso…' : erroreInvio && bozza ? 'Riprova invio' : 'Invia'}
            </button>
          </div>
        </form>
      )}
    </section>
  );
}

export default ChatRichiesta;
