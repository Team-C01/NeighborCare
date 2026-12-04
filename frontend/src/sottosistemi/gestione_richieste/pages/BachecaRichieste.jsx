import { useEffect, useState } from 'react';
import {
  accettaRichiesta,
  ottieniDettagliParziali,
  ottieniRichiesteAssegnate,
  ottieniRichiesteDisponibili,
} from '../services/richiestaService.js';
import ChatRichiesta from '../../gestione_comunicazione/pages/ChatRichiesta.jsx';
import './bacheca-richieste.css';

const CODICE_PERMESSO_NEGATO = 1;
const CODICE_POSIZIONE_NON_DISPONIBILE = 2;
const CODICE_TIMEOUT = 3;

function messaggioErroreGeolocalizzazione(errore) {
  if (errore?.code === CODICE_PERMESSO_NEGATO) {
    return 'Autorizzazione alla geolocalizzazione negata. Consenti l’accesso alla posizione e riprova.';
  }
  if (errore?.code === CODICE_POSIZIONE_NON_DISPONIBILE) {
    return 'La posizione non è disponibile. Verifica le impostazioni del dispositivo e riprova.';
  }
  if (errore?.code === CODICE_TIMEOUT) {
    return 'La richiesta della posizione è scaduta. Riprova.';
  }
  return 'Si è verificato un errore durante il recupero della posizione. Riprova.';
}

function messaggioErrore(errore, azione) {
  if (errore?.status === 401) {
    return 'Sessione non disponibile. Accedi di nuovo per continuare.';
  }
  if (errore?.status === 403) {
    return 'Non sei autorizzato: il tuo account Neighbor deve essere verificato.';
  }
  if (errore instanceof TypeError) {
    return `Errore di rete durante ${azione}. Controlla la connessione e riprova.`;
  }
  return `Non è stato possibile ${azione}. Riprova.`;
}

function orario(valore) {
  if (!valore) return 'Non indicato';
  const data = new Date(valore);
  return Number.isNaN(data.getTime())
    ? valore
    : data.toLocaleString('it-IT', { dateStyle: 'short', timeStyle: 'short' });
}

function BachecaRichieste({ identita }) {
  const [posizioneDisponibile, setPosizioneDisponibile] = useState(false);
  const [verificaPosizioneInCorso, setVerificaPosizioneInCorso] = useState(false);
  const [errorePosizione, setErrorePosizione] = useState('');
  const [richieste, setRichieste] = useState([]);
  const [caricamentoElenco, setCaricamentoElenco] = useState(false);
  const [erroreElenco, setErroreElenco] = useState('');
  const [tentativoElenco, setTentativoElenco] = useState(0);
  const [schermata, setSchermata] = useState('bacheca');
  const [idSelezionato, setIdSelezionato] = useState(null);
  const [dettagliParziali, setDettagliParziali] = useState(null);
  const [dettagliCompleti, setDettagliCompleti] = useState(null);
  const [caricamentoDettagli, setCaricamentoDettagli] = useState(false);
  const [azioneInCorso, setAzioneInCorso] = useState(false);
  const [erroreDettagli, setErroreDettagli] = useState('');
  const [erroreAccettazione, setErroreAccettazione] = useState(false);
  const [messaggio, setMessaggio] = useState('');
  const [bozzeChat, setBozzeChat] = useState({});
  const [richiesteAssegnate, setRichiesteAssegnate] = useState([]);
  const [caricamentoAssegnate, setCaricamentoAssegnate] = useState(true);
  const [erroreAssegnate, setErroreAssegnate] = useState('');
  const [richiestaChat, setRichiestaChat] = useState(null);

  useEffect(() => {
    let attivo = true;
    ottieniRichiesteAssegnate()
      .then((elenco) => {
        if (attivo) setRichiesteAssegnate(elenco);
      })
      .catch((errore) => {
        if (attivo) setErroreAssegnate(messaggioErrore(errore, 'caricare le richieste assegnate'));
      })
      .finally(() => {
        if (attivo) setCaricamentoAssegnate(false);
      });
    return () => {
      attivo = false;
    };
  }, []);

  useEffect(() => {
    if (!posizioneDisponibile) return undefined;
    let attivo = true;
    setCaricamentoElenco(true);
    setErroreElenco('');
    ottieniRichiesteDisponibili()
      .then((elenco) => {
        if (attivo) setRichieste(elenco);
      })
      .catch((errore) => {
        if (attivo) setErroreElenco(messaggioErrore(errore, 'caricare le richieste'));
      })
      .finally(() => {
        if (attivo) setCaricamentoElenco(false);
      });
    return () => {
      attivo = false;
    };
  }, [posizioneDisponibile, tentativoElenco]);

  function verificaGeolocalizzazione() {
    setPosizioneDisponibile(false);
    setRichieste([]);
    setIdSelezionato(null);
    setDettagliParziali(null);
    setDettagliCompleti(null);
    setSchermata('bacheca');
    setErroreElenco('');
    setErrorePosizione('');

    const geolocalizzazione = typeof navigator === 'undefined' ? undefined : navigator.geolocation;
    if (typeof geolocalizzazione?.getCurrentPosition !== 'function') {
      setVerificaPosizioneInCorso(false);
      setErrorePosizione('Questo browser non supporta la geolocalizzazione. Usa un browser compatibile e riprova.');
      return;
    }
    setVerificaPosizioneInCorso(true);
    try {
      geolocalizzazione.getCurrentPosition(
        () => {
          setPosizioneDisponibile(true);
          setVerificaPosizioneInCorso(false);
          setErrorePosizione('');
        },
        (errore) => {
          setPosizioneDisponibile(false);
          setVerificaPosizioneInCorso(false);
          setErrorePosizione(messaggioErroreGeolocalizzazione(errore));
        },
        { maximumAge: 0, timeout: 10000 },
      );
    } catch {
      setPosizioneDisponibile(false);
      setVerificaPosizioneInCorso(false);
      setErrorePosizione(messaggioErroreGeolocalizzazione());
    }
  }

  async function apriDettagli(idRichiesta) {
    if (!posizioneDisponibile) return;
    setIdSelezionato(idRichiesta);
    setSchermata('parziali');
    setDettagliParziali(null);
    setDettagliCompleti(null);
    setCaricamentoDettagli(true);
    setErroreDettagli('');
    setErroreAccettazione(false);
    setMessaggio('');
    try {
      const dettagli = await ottieniDettagliParziali(idRichiesta);
      setDettagliParziali(dettagli);
    } catch (errore) {
      if (errore?.status === 404 || errore?.status === 409) {
        setSchermata('bacheca');
        setMessaggio('La richiesta non è più disponibile. Elenco aggiornato.');
        setTentativoElenco((tentativo) => tentativo + 1);
      } else {
        setErroreDettagli(messaggioErrore(errore, 'caricare i dettagli'));
      }
    } finally {
      setCaricamentoDettagli(false);
    }
  }

  function tornaAllaBacheca() {
    setSchermata('bacheca');
    setIdSelezionato(null);
    setDettagliParziali(null);
    setDettagliCompleti(null);
    setErroreDettagli('');
    setErroreAccettazione(false);
    setAzioneInCorso(false);
    setTentativoElenco((tentativo) => tentativo + 1);
  }

  async function confermaAccettazione() {
    if (!posizioneDisponibile || idSelezionato === null || azioneInCorso) return;
    setAzioneInCorso(true);
    setErroreDettagli('');
    setErroreAccettazione(false);
    try {
      const risultato = await accettaRichiesta(idSelezionato);
      setDettagliCompleti(risultato);
      setDettagliParziali(null);
      setSchermata('completi');
    } catch (errore) {
      if (errore?.status === 404 || errore?.status === 409) {
        tornaAllaBacheca();
        setMessaggio('La richiesta non è più disponibile. È stata rimossa dalla bacheca.');
      } else {
        setErroreAccettazione(true);
        setErroreDettagli(
          errore instanceof TypeError
            ? 'Errore di rete durante la presa in carico. L’esito non è stato ricevuto; controlla la connessione e seleziona Nuovo tentativo.'
            : messaggioErrore(errore, 'accettare la richiesta'),
        );
      }
    } finally {
      setAzioneInCorso(false);
    }
  }

  return (
    <section
      className="bacheca-richieste"
      id="bacheca-richieste"
      aria-labelledby="titolo-bacheca-richieste"
    >
      <p className="etichetta">Neighbor</p>
      <h1 id="titolo-bacheca-richieste">Bacheca richieste</h1>

      {schermata === 'bacheca' && (
        <section className="bacheca-dettaglio" aria-labelledby="titolo-richieste-assegnate">
          <h2 id="titolo-richieste-assegnate">Le tue richieste</h2>
          {erroreAssegnate && <p className="messaggio-errore" role="alert">{erroreAssegnate}</p>}
          {caricamentoAssegnate && <p role="status">Caricamento delle richieste assegnate…</p>}
          {!caricamentoAssegnate && !erroreAssegnate && richiesteAssegnate.length === 0 && (
            <p>Non hai richieste assegnate.</p>
          )}
          {richiesteAssegnate.length > 0 && (
            <ul className="bacheca-elenco" aria-label="Richieste assegnate">
              {richiesteAssegnate.map((richiesta) => (
                <li key={richiesta.idRichiesta}>
                  <div>
                    <strong>{richiesta.codiceRichiesta}</strong>
                    <span>{richiesta.stato}</span>
                  </div>
                  <button
                    className="pulsante-secondario"
                    type="button"
                    onClick={() => {
                      setIdSelezionato(richiesta.idRichiesta);
                      setRichiestaChat(richiesta);
                      setSchermata('chat');
                    }}
                  >
                    Apri chat
                  </button>
                </li>
              ))}
            </ul>
          )}
        </section>
      )}

      {!posizioneDisponibile && schermata === 'bacheca' && (
        <div className="bacheca-posizione">
          <p>Attiva la geolocalizzazione per accedere alle richieste della tua comunità.</p>
          <p>La posizione serve solo a verificare il permesso e non viene inviata al sistema.</p>
          {errorePosizione && (
            <p className="messaggio-errore" role="alert">{errorePosizione}</p>
          )}
          <button
            className="pulsante-primario"
            type="button"
            disabled={verificaPosizioneInCorso}
            onClick={verificaGeolocalizzazione}
          >
            {verificaPosizioneInCorso
              ? 'Verifica posizione…'
              : errorePosizione
                ? 'Riprova geolocalizzazione'
                : 'Attiva geolocalizzazione'}
          </button>
        </div>
      )}

      {erroreElenco && <p className="messaggio-errore" role="alert">{erroreElenco}</p>}
      {messaggio && <p className="bacheca-messaggio" role="status">{messaggio}</p>}

      {posizioneDisponibile && schermata === 'bacheca' && (
        <>
          <button
            className="pulsante-secondario"
            type="button"
            disabled={caricamentoElenco}
            onClick={() => setTentativoElenco((tentativo) => tentativo + 1)}
          >
            {caricamentoElenco ? 'Aggiornamento…' : 'Aggiorna bacheca'}
          </button>
          {caricamentoElenco && <p role="status">Caricamento delle richieste…</p>}
          {erroreElenco && (
            <button
              className="pulsante-secondario"
              type="button"
              onClick={() => setTentativoElenco((tentativo) => tentativo + 1)}
            >
              Riprova
            </button>
          )}
          {!caricamentoElenco && !erroreElenco && richieste.length === 0 && (
            <p>Al momento non ci sono richieste in attesa nella tua comunità.</p>
          )}
          {!erroreElenco && richieste.length > 0 && (
            <ul className="bacheca-elenco" aria-label="Richieste in attesa">
              {richieste.map((richiesta) => (
                <li key={richiesta.idRichiesta}>
                  <div>
                    <strong>{richiesta.codiceRichiesta}</strong>
                    <span>{richiesta.tipologiaCommissione}</span>
                  </div>
                  <button
                    className="pulsante-secondario"
                    type="button"
                    disabled={caricamentoElenco}
                    onClick={() => apriDettagli(richiesta.idRichiesta)}
                  >
                    Visualizza dettagli
                  </button>
                </li>
              ))}
            </ul>
          )}
        </>
      )}

      {schermata === 'parziali' && (
        <div className="bacheca-dettaglio" aria-live="polite">
          <h2>Dettagli parziali</h2>
          {caricamentoDettagli && <p role="status">Caricamento dei dettagli…</p>}
          {erroreDettagli && (
            <div role="alert">
              <p className="messaggio-errore">{erroreDettagli}</p>
              {idSelezionato !== null && !erroreAccettazione && (
                <button
                  className="pulsante-secondario"
                  type="button"
                  disabled={caricamentoDettagli}
                  onClick={() => apriDettagli(idSelezionato)}
                >
                  Riprova
                </button>
              )}
              {!erroreAccettazione && (
                <button
                  className="pulsante-secondario"
                  type="button"
                  onClick={tornaAllaBacheca}
                >
                  Torna alla bacheca
                </button>
              )}
            </div>
          )}
          {dettagliParziali && (
            <>
              <dl>
                <div><dt>Codice richiesta</dt><dd>{dettagliParziali.codiceRichiesta}</dd></div>
                <div><dt>Luogo di ritiro</dt><dd>{dettagliParziali.luogoRitiro}</dd></div>
                <div><dt>Luogo di consegna</dt><dd>{dettagliParziali.luogoConsegna}</dd></div>
                <div>
                  <dt>Fascia oraria di consegna</dt>
                  <dd>{orario(dettagliParziali.inizioFasciaConsegna)} – {orario(dettagliParziali.fineFasciaConsegna)}</dd>
                </div>
              </dl>
              <div className="bacheca-azioni">
                <button
                  className="pulsante-secondario"
                  type="button"
                  disabled={azioneInCorso}
                  onClick={tornaAllaBacheca}
                >
                  Annulla
                </button>
                <button
                  className="pulsante-primario"
                  type="button"
                  disabled={azioneInCorso}
                  onClick={confermaAccettazione}
                >
                  {azioneInCorso
                    ? 'Presa in carico…'
                    : erroreAccettazione
                      ? 'Nuovo tentativo'
                      : 'Accetta richiesta'}
                </button>
              </div>
            </>
          )}
        </div>
      )}

      {schermata === 'completi' && dettagliCompleti && (
        <div className="bacheca-dettaglio" aria-live="polite">
          <h2>Richiesta presa in carico</h2>
          <p className="bacheca-messaggio" role="status">
            Hai accettato la richiesta. Il Beneficiario è stato informato.
          </p>
          <dl>
            <div><dt>Codice richiesta</dt><dd>{dettagliCompleti.codiceRichiesta}</dd></div>
            <div><dt>Tipologia</dt><dd>{dettagliCompleti.tipologiaCommissione}</dd></div>
            <div><dt>Descrizione</dt><dd>{dettagliCompleti.descrizione}</dd></div>
            <div><dt>Luogo di ritiro</dt><dd>{dettagliCompleti.luogoRitiro}</dd></div>
            <div><dt>Luogo di consegna</dt><dd>{dettagliCompleti.luogoConsegna}</dd></div>
            <div>
              <dt>Fascia oraria di consegna</dt>
              <dd>{orario(dettagliCompleti.inizioFasciaConsegna)} – {orario(dettagliCompleti.fineFasciaConsegna)}</dd>
            </div>
            <div>
              <dt>Beneficiario</dt>
              <dd>{dettagliCompleti.nomeBeneficiario} {dettagliCompleti.cognomeBeneficiario}</dd>
            </div>
          </dl>
          <button className="pulsante-secondario" type="button" onClick={tornaAllaBacheca}>
            Torna alla bacheca
          </button>
          <button
            className="pulsante-primario"
            type="button"
            onClick={() => {
              setRichiestaChat({
                idRichiesta: idSelezionato,
                codiceRichiesta: dettagliCompleti.codiceRichiesta,
              });
              setSchermata('chat');
            }}
          >
            Apri chat con il Beneficiario
          </button>
        </div>
      )}

      {schermata === 'chat' && idSelezionato !== null && richiestaChat && (
        <ChatRichiesta
          idRichiesta={richiestaChat.idRichiesta}
          codiceRichiesta={richiestaChat.codiceRichiesta}
          bozzaIniziale={bozzeChat[richiestaChat.idRichiesta] || ''}
          onBozzaChange={(bozza) => setBozzeChat((precedenti) => ({
            ...precedenti,
            [richiestaChat.idRichiesta]: bozza,
          }))}
          onChiudi={() => {
            setRichiestaChat(null);
            setSchermata(
              dettagliCompleti?.codiceRichiesta === richiestaChat.codiceRichiesta
                ? 'completi'
                : 'bacheca',
            );
          }}
        />
      )}
    </section>
  );
}

export default BachecaRichieste;
