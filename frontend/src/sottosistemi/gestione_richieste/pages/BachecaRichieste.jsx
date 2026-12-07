import { useEffect, useState } from 'react';
import {
  accettaRichiesta,
  ottieniDettagliCompleti,
  ottieniDettagliParziali,
  ottieniRichiesteAssegnate,
  ottieniRichiesteDisponibili,
} from '../services/richiestaService.js';
import ChatRichiesta from '../../gestione_comunicazione/pages/ChatRichiesta.jsx';
import { inizialiPersona } from '../../../utilities/iniziali.js';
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

function formattaData(valore) {
  if (!valore) return '';
  const data = new Date(valore);
  return Number.isNaN(data.getTime())
    ? String(valore)
    : data.toLocaleDateString('it-IT');
}

function formattaOra(valore) {
  if (!valore) return '';
  const data = new Date(valore);
  return Number.isNaN(data.getTime())
    ? String(valore)
    : data.toLocaleTimeString('it-IT', { hour: '2-digit', minute: '2-digit' });
}

function formattaFascia(dataRiferimento, inizio, fine) {
  const giorno = formattaData(dataRiferimento || inizio || fine);
  const oraInizio = formattaOra(inizio);
  const oraFine = formattaOra(fine);
  const fascia = oraInizio && oraFine
    ? `${oraInizio} – ${oraFine}`
    : (oraInizio || oraFine);

  if (giorno && fascia) return `${giorno} • ${fascia}`;
  return giorno || fascia || 'Non indicato';
}

/**
 * Rettangolo in stile spoiler per indicare il numero civico oscurato prima dell'accettazione.
 */
function CivicoOscurato() {
  const [aperto, setAperto] = useState(false);

  return (
    <span className="bacheca-spoiler-contenitore">
      <button
        type="button"
        className="bacheca-spoiler"
        aria-label="Numero civico oscurato prima dell’accettazione"
        aria-expanded={aperto}
        onClick={() => setAperto(true)}
        onMouseEnter={() => setAperto(true)}
        onMouseLeave={() => setAperto(false)}
        onFocus={() => setAperto(true)}
        onBlur={() => setAperto(false)}
      />
      {aperto && (
        <span className="bacheca-spoiler-tooltip" role="tooltip">
          Dati oscurati
          <br />
          prima dell’accettazione
        </span>
      )}
    </span>
  );
}

function IndirizzoTappa({ indirizzo, oscuraCivico }) {
  if (!indirizzo) {
    return <span className="bacheca-tappa-segnaposto">Disponibile nei dettagli</span>;
  }
  if (!oscuraCivico) {
    return indirizzo;
  }
  const parti = indirizzo.split(/civico oscurato/i);
  if (parti.length > 1) {
    return parti.map((parte, indice) => (
      <span key={indice}>
        {parte}
        {indice < parti.length - 1 && <CivicoOscurato />}
      </span>
    ));
  }
  return (
    <>
      {indirizzo}
      {' '}
      <CivicoOscurato />
    </>
  );
}

/**
 * Mostra il percorso ritiro -> consegna con indicatori visivi coerenti.
 */
function PercorsoRichiesta({ luogoRitiro, luogoConsegna, oscuraCivico = false }) {
  return (
    <div className="bacheca-percorso">
      <div className="bacheca-tappa">
        <span className="bacheca-pallino-ritiro" aria-hidden="true" />
        <div className="bacheca-linea-percorso" aria-hidden="true" />
        <div>
          <span className="bacheca-tappa-etichetta">Da (Ritiro)</span>
          <strong className="bacheca-tappa-valore">
            <IndirizzoTappa indirizzo={luogoRitiro} oscuraCivico={oscuraCivico} />
          </strong>
        </div>
      </div>
      <div className="bacheca-tappa">
        <span className="bacheca-quadrato-consegna" aria-hidden="true" />
        <div>
          <span className="bacheca-tappa-etichetta">A (Consegna)</span>
          <strong className="bacheca-tappa-valore">
            <IndirizzoTappa indirizzo={luogoConsegna} oscuraCivico={oscuraCivico} />
          </strong>
        </div>
      </div>
    </div>
  );
}

function FasceRichiesta({ richiesta, compatta = false }) {
  return (
    <div className={compatta ? 'bacheca-fasce bacheca-fasce--compatto' : 'bacheca-fasce'}>
      <div className="bacheca-fascia-riga">
        <span className="bacheca-fascia-etichetta">Ritiro</span>
        <span className="bacheca-fascia-valore">
          {formattaFascia(richiesta.dataRitiro, richiesta.inizioFasciaRitiro, richiesta.fineFasciaRitiro)}
        </span>
      </div>
      <div className="bacheca-fascia-riga">
        <span className="bacheca-fascia-etichetta">Consegna</span>
        <span className="bacheca-fascia-valore">
          {formattaFascia(richiesta.dataConsegna, richiesta.inizioFasciaConsegna, richiesta.fineFasciaConsegna)}
        </span>
      </div>
    </div>
  );
}

/**
 * Mostra i dati riepilogativi di una richiesta in modo uniforme tra bacheca e dettagli.
 */
export function ContenutoRiepilogoRichiesta({
  richiesta,
  oscuraCivico = true,
  mostraStato = false,
  mostraBeneficiario = false,
  mostraNeighbor = false,
  compatto = false,
}) {
  if (compatto) {
    return (
      <div className="bacheca-riepilogo-compatto">
        <div className="bacheca-dettaglio-meta">
          <span className="bacheca-pill-codice">{richiesta.codiceRichiesta}</span>
          {mostraStato && richiesta.stato && (
            <span className="bacheca-badge-stato">{richiesta.stato}</span>
          )}
        </div>
        {richiesta.tipologiaCommissione && (
          <strong className="bacheca-riepilogo-titolo">{richiesta.tipologiaCommissione}</strong>
        )}
        {mostraBeneficiario && richiesta.nomeBeneficiario && (
          <div className="bacheca-beneficiario-riga bacheca-beneficiario-riga--compatto">
            <span className="bacheca-avatar-beneficiario bacheca-avatar-beneficiario--piccolo" aria-hidden="true">
              {inizialiPersona(
                richiesta.nomeBeneficiario,
                richiesta.cognomeBeneficiario,
                'B',
              )}
            </span>
            <strong className="bacheca-beneficiario-nome">
              {richiesta.nomeBeneficiario} {richiesta.cognomeBeneficiario}
            </strong>
          </div>
        )}
        <FasceRichiesta richiesta={richiesta} compatta />
      </div>
    );
  }

  return (
    <>
      <div className="bacheca-dettaglio-meta">
        <span className="bacheca-pill-codice">{richiesta.codiceRichiesta}</span>
        {mostraStato && richiesta.stato && (
          <span className="bacheca-badge-stato">{richiesta.stato}</span>
        )}
      </div>
      {mostraBeneficiario && richiesta.nomeBeneficiario && (
        <div className="bacheca-beneficiario-riga">
          <span className="bacheca-avatar-beneficiario bacheca-avatar-beneficiario--piccolo" aria-hidden="true">
            {inizialiPersona(
              richiesta.nomeBeneficiario,
              richiesta.cognomeBeneficiario,
              'B',
            )}
          </span>
          <div>
            <strong className="bacheca-beneficiario-nome">
              {richiesta.nomeBeneficiario} {richiesta.cognomeBeneficiario}
            </strong>
            <span className="bacheca-beneficiario-codice">Beneficiario</span>
          </div>
        </div>
      )}
      {mostraNeighbor && richiesta.nomeNeighbor && (
        <div className="bacheca-beneficiario-riga">
          <span className="bacheca-avatar-beneficiario bacheca-avatar-beneficiario--piccolo" aria-hidden="true">
            {inizialiPersona(
              richiesta.nomeNeighbor,
              richiesta.cognomeNeighbor,
              'N',
            )}
          </span>
          <div>
            <strong className="bacheca-beneficiario-nome">
              {richiesta.nomeNeighbor} {richiesta.cognomeNeighbor}
            </strong>
            <span className="bacheca-beneficiario-codice">Neighbor</span>
          </div>
        </div>
      )}
      {richiesta.tipologiaCommissione && (
        <strong className="bacheca-riepilogo-titolo">{richiesta.tipologiaCommissione}</strong>
      )}
      {richiesta.descrizione && (
        <p className="bacheca-dettaglio-descrizione">{richiesta.descrizione}</p>
      )}
      {(richiesta.dataRitiro || richiesta.inizioFasciaRitiro || richiesta.fineFasciaRitiro
        || richiesta.dataConsegna || richiesta.inizioFasciaConsegna || richiesta.fineFasciaConsegna) && (
        <FasceRichiesta richiesta={richiesta} />
      )}
      <PercorsoRichiesta
        luogoRitiro={richiesta.luogoRitiro}
        luogoConsegna={richiesta.luogoConsegna}
        oscuraCivico={oscuraCivico}
      />
    </>
  );
}

function BachecaRichieste({ identita, sezione = 'tutte', onTornaDashboard }) {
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

  const [appenaAccettata, setAppenaAccettata] = useState(false);
  const [mostraAvvisoAccettazione, setMostraAvvisoAccettazione] = useState(false);
  const [messaggioInUscita, setMessaggioInUscita] = useState(false);
  const [avvisoAccettazioneInUscita, setAvvisoAccettazioneInUscita] = useState(false);

  useEffect(() => {
    if (!messaggio) return undefined;
    const timerUscita = window.setTimeout(() => setMessaggioInUscita(true), 4800);
    const timerRimozione = window.setTimeout(() => setMessaggio(''), 5000);
    return () => {
      window.clearTimeout(timerUscita);
      window.clearTimeout(timerRimozione);
    };
  }, [messaggio]);

  useEffect(() => {
    if (!mostraAvvisoAccettazione) return undefined;
    const timerUscita = window.setTimeout(() => setAvvisoAccettazioneInUscita(true), 4800);
    const timerRimozione = window.setTimeout(() => setMostraAvvisoAccettazione(false), 5000);
    return () => {
      window.clearTimeout(timerUscita);
      window.clearTimeout(timerRimozione);
    };
  }, [mostraAvvisoAccettazione]);

  function mostraMessaggio(testo) {
    setMessaggioInUscita(false);
    setMessaggio(testo);
  }

  useEffect(() => {
    let attivo = true;
    ottieniRichiesteAssegnate()
      .then(async (elenco) => {
        const arricchite = await Promise.all(
          elenco.map(async (item) => {
            if (item.luogoRitiro || item.tipologiaCommissione) return item;
            try {
              const completi = await ottieniDettagliCompleti(item.idRichiesta);
              return { ...item, ...completi };
            } catch {
              return { ...item, erroreDettagliCompleti: true };
            }
          }),
        );
        if (attivo) setRichiesteAssegnate(arricchite);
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
      .then(async (elenco) => {
        const arricchite = await Promise.all(
          elenco.map(async (item) => {
            if (item.luogoRitiro || item.luogoConsegna) return item;
            try {
              const parziali = await ottieniDettagliParziali(item.idRichiesta);
              return { ...item, ...parziali };
            } catch {
              return item;
            }
          }),
        );
        if (attivo) setRichieste(arricchite);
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
    setAppenaAccettata(false);
    setMostraAvvisoAccettazione(false);
    setSchermata('parziali');
    setDettagliParziali(null);
    setDettagliCompleti(null);
    setCaricamentoDettagli(true);
    setErroreDettagli('');
    setErroreAccettazione(false);
    mostraMessaggio('');
    try {
      const dettagli = await ottieniDettagliParziali(idRichiesta);
      setDettagliParziali(dettagli);
    } catch (errore) {
      if (errore?.status === 404 || errore?.status === 409) {
        setSchermata('bacheca');
        mostraMessaggio('La richiesta non è più disponibile. Elenco aggiornato.');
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
    setMostraAvvisoAccettazione(false);
    setAvvisoAccettazioneInUscita(false);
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
      setAppenaAccettata(true);
      setAvvisoAccettazioneInUscita(false);
      setMostraAvvisoAccettazione(true);
      setDettagliParziali(null);
      setSchermata('completi');
    } catch (errore) {
      if (errore?.status === 404 || errore?.status === 409) {
        tornaAllaBacheca();
        mostraMessaggio('La richiesta non è più disponibile. È stata rimossa dalla bacheca.');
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

  const mostraAssegnate = sezione === 'tutte' || sezione === 'assegnate';
  const mostraDisponibili = sezione === 'tutte' || sezione === 'disponibili';
  const dettagliChat = dettagliCompleti?.codiceRichiesta === richiestaChat?.codiceRichiesta
    ? dettagliCompleti
    : null;

  return (
    <section
      className={schermata === 'chat'
        ? 'bacheca-richieste bacheca-richieste--chat'
        : 'bacheca-richieste'}
      id="bacheca-richieste"
      aria-labelledby="titolo-bacheca-richieste"
    >
      <header className="bacheca-intestazione">
        {!onTornaDashboard && <p className="etichetta">Neighbor</p>}
        <div className="bacheca-barra-titolo">
          {onTornaDashboard && (
            <button
              type="button"
              className="bacheca-pulsante-indietro"
              aria-label="Torna alla Dashboard"
              onClick={onTornaDashboard}
            >
              <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                <path d="M15 18l-6-6 6-6" />
              </svg>
            </button>
          )}
          <h1 id="titolo-bacheca-richieste">
            {sezione === 'assegnate' ? 'Richieste in Carico' : 'Bacheca Richieste'}
          </h1>
        </div>
        {(identita?.nome || onTornaDashboard) && (
          <p className="bacheca-sottotitolo">
            {sezione === 'assegnate'
              ? 'Le richieste che hai accettato'
              : 'Richieste compatibili nella tua comunità'}
          </p>
        )}
      </header>

      {schermata === 'bacheca' && mostraAssegnate && (
        <section className="bacheca-sezione-assegnate" aria-labelledby="titolo-richieste-assegnate">
          <div className="bacheca-sezione-titolo">
            <h2 id="titolo-richieste-assegnate">
              {sezione === 'assegnate' ? 'Richieste accettate' : 'Le tue richieste'}
            </h2>
            {richiesteAssegnate.length > 0 && (
              <span className="bacheca-conteggio">{richiesteAssegnate.length}</span>
            )}
          </div>
          {erroreAssegnate && <p className="messaggio-errore" role="alert">{erroreAssegnate}</p>}
          {caricamentoAssegnate && <p className="bacheca-stato-vuoto" role="status">Caricamento delle richieste assegnate…</p>}
          {!caricamentoAssegnate && !erroreAssegnate && richiesteAssegnate.length === 0 && (
            <p className="bacheca-stato-vuoto">Non hai richieste assegnate.</p>
          )}
          {richiesteAssegnate.length > 0 && (
            <ul className="bacheca-elenco-assegnate" aria-label="Richieste assegnate">
              {richiesteAssegnate.map((richiesta) => (
                <li className="bacheca-card-assegnata" key={richiesta.idRichiesta}>
                  <ContenutoRiepilogoRichiesta
                    richiesta={richiesta}
                    mostraStato
                    mostraBeneficiario
                    compatto
                  />
                  {richiesta.erroreDettagliCompleti && (
                    <p className="messaggio-errore" role="alert">
                      Non è stato possibile caricare i dettagli completi; le informazioni di ritiro potrebbero non essere disponibili.
                      Riprova con «Apri dettagli completi».
                    </p>
                  )}
                  <div className="bacheca-card-disponibile-piede">
                    <button
                      className="bacheca-pulsante-dettagli bacheca-pulsante-dettagli--verde"
                      type="button"
                      onClick={async () => {
                        setIdSelezionato(richiesta.idRichiesta);
                        setAppenaAccettata(false);
                        setMostraAvvisoAccettazione(false);
                        if (richiesta.luogoRitiro && richiesta.nomeBeneficiario) {
                          setDettagliCompleti(richiesta);
                          setSchermata('completi');
                          return;
                        }
                        try {
                          const completi = await ottieniDettagliCompleti(richiesta.idRichiesta);
                          setRichiesteAssegnate((precedenti) => precedenti.map((elemento) => (
                            elemento.idRichiesta === richiesta.idRichiesta
                              ? { ...elemento, ...completi, erroreDettagliCompleti: false }
                              : elemento
                          )));
                          setDettagliCompleti(completi);
                          setSchermata('completi');
                        } catch {
                          setRichiesteAssegnate((precedenti) => precedenti.map((elemento) => (
                            elemento.idRichiesta === richiesta.idRichiesta
                              ? { ...elemento, erroreDettagliCompleti: true }
                              : elemento
                          )));
                        }
                      }}
                    >
                      Apri dettagli completi
                    </button>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </section>
      )}

      {!posizioneDisponibile && schermata === 'bacheca' && mostraDisponibili && (
        <div className="bacheca-posizione">
          <div className="bacheca-posizione-testo">
            <span className="bacheca-icona-posizione" aria-hidden="true">
              <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" strokeWidth="2">
                <path d="M12 21s-6-5.3-6-10a6 6 0 1 1 12 0c0 4.7-6 10-6 10z" />
                <circle cx="12" cy="11" r="2.2" />
              </svg>
            </span>
            <div>
              <p className="bacheca-posizione-titolo">
                Attiva la geolocalizzazione per visualizzare le richieste disponibili
              </p>
              <p className="bacheca-posizione-nota">
                La posizione serve solo a verificare il permesso e non viene inviata al sistema
              </p>
            </div>
          </div>
          {errorePosizione && (
            <p className="messaggio-errore" role="alert">{errorePosizione}</p>
          )}
          <button
            className="pulsante-primario bacheca-pulsante-pieno"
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
      {messaggio && (
        <p
          className={`messaggio-successo${messaggioInUscita ? ' messaggio-successo--in-uscita' : ''}`}
          role="status"
        >
          {messaggio}
        </p>
      )}

      {posizioneDisponibile && schermata === 'bacheca' && mostraDisponibili && (
        <div className="bacheca-sezione-disponibili">
          <div className="bacheca-elenco-intestazione">
            <h2>Richieste disponibili</h2>
            <button
              className="bacheca-pulsante-aggiorna"
              type="button"
              aria-label={caricamentoElenco ? 'Aggiornamento bacheca in corso' : 'Aggiorna bacheca'}
              title="Aggiorna bacheca"
              disabled={caricamentoElenco}
              onClick={() => setTentativoElenco((tentativo) => tentativo + 1)}
            >
              <svg
                className={caricamentoElenco ? 'bacheca-icona-aggiorna bacheca-icona-aggiorna--attiva' : 'bacheca-icona-aggiorna'}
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
                <path d="M21 12a9 9 0 1 1-2.64-6.36" />
                <polyline points="21 3 21 9 15 9" />
              </svg>
            </button>
          </div>
          {caricamentoElenco && <p className="bacheca-stato-vuoto" role="status">Caricamento delle richieste…</p>}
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
            <p className="bacheca-stato-vuoto">
              Al momento non ci sono richieste in attesa nella tua comunità.
            </p>
          )}
          {!erroreElenco && richieste.length > 0 && (
            <ul className="bacheca-elenco" aria-label="Richieste in attesa">
              {richieste.map((richiesta) => (
                <li className="bacheca-card-disponibile" key={richiesta.idRichiesta}>
                  <ContenutoRiepilogoRichiesta richiesta={richiesta} compatto />
                  <div className="bacheca-card-disponibile-piede">
                    <button
                      className="bacheca-pulsante-dettagli"
                      type="button"
                      disabled={caricamentoElenco}
                      onClick={() => apriDettagli(richiesta.idRichiesta)}
                    >
                      Visualizza dettagli
                    </button>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </div>
      )}

      {schermata === 'parziali' && (
        <div key={schermata} className="bacheca-dettaglio" aria-live="polite">
          <h2>Dettagli parziali</h2>
          {caricamentoDettagli && <p role="status">Caricamento dei dettagli…</p>}
          {erroreDettagli && (
            <div role="alert">
              <p className="messaggio-errore">{erroreDettagli}</p>
              <div className="bacheca-azioni">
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
            </div>
          )}
          {dettagliParziali && (
            <>
              <div className="bacheca-scheda-dettaglio">
                <ContenutoRiepilogoRichiesta
                  richiesta={{
                    ...richieste.find((item) => item.idRichiesta === idSelezionato),
                    ...dettagliParziali,
                  }}
                />
              </div>
              <div className="bacheca-azioni bacheca-azioni--priorita-positiva">
                <button
                  className="pulsante-secondario"
                  type="button"
                  disabled={azioneInCorso}
                  onClick={tornaAllaBacheca}
                >
                  Annulla
                </button>
                <button
                  className="pulsante-primario bacheca-pulsante-con-icona"
                  type="button"
                  disabled={azioneInCorso}
                  onClick={confermaAccettazione}
                >
                  {!azioneInCorso && !erroreAccettazione && (
                    <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                      <polyline points="20 6 9 17 4 12" />
                    </svg>
                  )}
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
        <div key={schermata} className="bacheca-dettaglio" aria-live="polite">
          <h2>{appenaAccettata ? 'Richiesta presa in carico' : 'Dettagli completi'}</h2>
          {mostraAvvisoAccettazione && (
            <p
              className={`messaggio-successo${avvisoAccettazioneInUscita
                ? ' messaggio-successo--in-uscita'
                : ''}`}
              role="status"
            >
              Hai accettato la richiesta. Il Beneficiario è stato informato.
            </p>
          )}
          <div className="bacheca-scheda-dettaglio">
            <ContenutoRiepilogoRichiesta
              richiesta={dettagliCompleti}
              oscuraCivico={false}
              mostraStato
              mostraBeneficiario
            />
          </div>
          <div className="bacheca-azioni bacheca-azioni--priorita-positiva">
            <button
              className="pulsante-secondario"
              type="button"
              onClick={tornaAllaBacheca}
            >
              Indietro
            </button>
            <button
              className="pulsante-primario bacheca-pulsante-con-icona"
              type="button"
              onClick={() => {
                setRichiestaChat({
                  idRichiesta: idSelezionato,
                  codiceRichiesta: dettagliCompleti.codiceRichiesta,
                });
                setSchermata('chat');
              }}
            >
              <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z" />
              </svg>
              Apri chat
            </button>
          </div>
        </div>
      )}

      {schermata === 'chat' && idSelezionato !== null && richiestaChat && (
        <ChatRichiesta
          idRichiesta={richiestaChat.idRichiesta}
          codiceRichiesta={richiestaChat.codiceRichiesta}
          nomeInterlocutore={dettagliChat?.nomeBeneficiario}
          cognomeInterlocutore={dettagliChat?.cognomeBeneficiario}
          fallbackInterlocutore="Beneficiario"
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
