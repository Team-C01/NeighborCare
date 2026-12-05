import { useEffect, useState } from 'react';
import logo from '../assets/images/logo.png';
import NavigazioneRuolo from './NavigazioneRuolo.jsx';
import BachecaRichieste from '../sottosistemi/gestione_richieste/pages/BachecaRichieste.jsx';
import NuovaRichiesta from '../sottosistemi/gestione_richieste/pages/NuovaRichiesta.jsx';
import { ottieniRichiesteMie, ottieniRichiesteAssegnate } from '../sottosistemi/gestione_richieste/services/richiestaService.js';
import ElencoNeighborInAttesa from '../sottosistemi/gestione_neighbor/pages/ElencoNeighborInAttesa.jsx';
import ElencoNeighborVerificati from '../sottosistemi/gestione_neighbor/pages/ElencoNeighborVerificati.jsx';
import ChatRichiesta from '../sottosistemi/gestione_comunicazione/pages/ChatRichiesta.jsx';
import { inizialiPersona } from '../utilities/iniziali.js';
import './dashboard-coordinatore.css';
import './dashboard-neighbor.css';

const RUOLI = {
  BENEFICIARIO: {
    nome: 'Beneficiario',
    titolo: 'La tua dashboard',
    descrizione: 'Da qui potrai consultare le funzionalità disponibili per il tuo ruolo.',
  },
  NEIGHBOR: {
    nome: 'Neighbor',
    titolo: 'La tua dashboard',
    descrizione: 'Da qui potrai consultare le funzionalità disponibili per il tuo ruolo.',
  },
  COORDINATORE: {
    nome: 'Coordinatore',
    titolo: 'La tua dashboard',
    descrizione: 'Da qui potrai consultare le funzionalità disponibili per il tuo ruolo.',
  },
};

const STATI_RICHIESTA_IN_CARICO = new Set(['ACCETTATA', 'RITIRATA']);

function messaggioErroreCaricamentoRichieste(errore) {
  if (errore?.status === 401) {
    return 'Sessione non disponibile';
  }
  if (errore?.status === 403) {
    return 'Non sei autorizzato a consultare le richieste.';
  }
  if (errore instanceof TypeError) {
    return 'Errore di rete durante il caricamento delle richieste.';
  }
  return 'Non è stato possibile caricare le richieste.';
}

/**
 * Scorre la vista verso una sezione della dashboard se presente nel DOM.
 */
function scorriAllaSezione(idSezione) {
  document.getElementById(idSezione)?.scrollIntoView?.({
    behavior: 'smooth',
    block: 'start',
  });
}

/**
 * Marchio NeighborCare con icona vettoriale e testo accessibile per la sidebar.
 */
function LogoNeighborCare() {
  return <img className="marchio-icona" src={logo} alt="NeighborCare" />;
}

/**
 * Dashboard dedicata al ruolo Coordinatore con sidebar, banner e gestione Neighbor.
 */
function DashboardCoordinatore({ identita, dettaglioRuolo, onLogout, logoutInCorso, errore }) {
  const [conteggioInAttesa, setConteggioInAttesa] = useState(0);
  const [sezioneAttiva, setSezioneAttiva] = useState('contenuto-principale');
  const nomeVisualizzato = identita.nome || dettaglioRuolo.nome;

  function selezionaSezione(idSezione) {
    setSezioneAttiva(idSezione);
    scorriAllaSezione(idSezione);
  }

  return (
    <div className="layout-dashboard layout-coordinatore">
      <aside className="coordinatore-sidebar">
        <a
          className="marchio-coordinatore"
          href="#contenuto-principale"
          onClick={() => selezionaSezione('contenuto-principale')}
        >
          <LogoNeighborCare />
        </a>

        <div className="coordinatore-profilo">
          <span className="coordinatore-avatar" aria-hidden="true">
            {inizialiPersona(identita.nome, identita.cognome, 'C')}
          </span>
          <div className="coordinatore-profilo-testo">
            <span className="coordinatore-nome">
              {identita.nome} {identita.cognome}
            </span>
            <span className="ruolo-utente">{dettaglioRuolo.nome}</span>
          </div>
        </div>

        <NavigazioneRuolo
          ruolo={dettaglioRuolo.nome}
          conteggioInAttesa={conteggioInAttesa}
          sezioneAttiva={sezioneAttiva}
          onSelezionaSezione={selezionaSezione}
        />
      </aside>

      <div className="coordinatore-principale">
        <header className="intestazione-coordinatore">
          <h1 className="titolo-panoramica" id="titolo-dashboard">
            {dettaglioRuolo.titolo}
          </h1>
          <button
            className="pulsante-secondario pulsante-esci-coordinatore"
            type="button"
            onClick={onLogout}
            disabled={logoutInCorso}
          >
            {logoutInCorso ? 'Uscita in corso…' : 'Esci'}
          </button>
        </header>

        <main
          className="contenuto-dashboard contenuto-coordinatore"
          id="contenuto-principale"
          tabIndex="-1"
        >
          {errore && <p className="messaggio-errore" role="alert">{errore}</p>}

          <div className="coordinatore-banner" aria-labelledby="titolo-benvenuto-coordinatore">
            <span
              className="coordinatore-banner-cerchio coordinatore-banner-cerchio-uno"
              aria-hidden="true"
            />
            <span
              className="coordinatore-banner-cerchio coordinatore-banner-cerchio-due"
              aria-hidden="true"
            />
            <h2 id="titolo-benvenuto-coordinatore">Benvenuto, {nomeVisualizzato}!</h2>
            <p>{dettaglioRuolo.descrizione}</p>
            <button
              className="coordinatore-cta"
              type="button"
              onClick={() => selezionaSezione('sezione-neighbor-in-attesa')}
            >
              {conteggioInAttesa > 0
                ? `Gestisci Neighbor in attesa (${conteggioInAttesa})`
                : 'Gestisci Neighbor in attesa'}
            </button>
          </div>

          <div id="sezione-neighbor-in-attesa">
            <ElencoNeighborInAttesa onConteggioChange={setConteggioInAttesa} />
          </div>
          <div id="sezione-neighbor-verificati">
            <ElencoNeighborVerificati />
          </div>
        </main>
      </div>
    </div>
  );
}

function DashboardRuolo({ identita, onLogout, logoutInCorso, errore }) {
  const dettaglioRuolo = RUOLI[identita.ruolo];
  const [mostraForm, setMostraForm] = useState(false);
  const [richieste, setRichieste] = useState([]);
  const [erroreRichieste, setErroreRichieste] = useState('');
  const [confermaCreazione, setConfermaCreazione] = useState('');
  const [richiestaChat, setRichiestaChat] = useState(null);
  const [bozzeChat, setBozzeChat] = useState({});
  const [vistaNeighbor, setVistaNeighbor] = useState('dashboard');
  const [conteggioInCarico, setConteggioInCarico] = useState(null);
  const [erroreConteggioInCarico, setErroreConteggioInCarico] = useState('');
  const [erroreConteggioInCaricoInUscita, setErroreConteggioInCaricoInUscita] = useState(false);

  useEffect(() => {
    if (identita.ruolo !== 'BENEFICIARIO') {
      return;
    }
    let attivo = true;
    ottieniRichiesteMie()
      .then((elenco) => {
        if (attivo) setRichieste(elenco);
      })
      .catch((erroreCaricamento) => {
        if (attivo) {
          setErroreRichieste(messaggioErroreCaricamentoRichieste(erroreCaricamento));
        }
      });
    return () => { attivo = false; };
  }, [identita.ruolo]);

  useEffect(() => {
    if (!erroreConteggioInCarico) return undefined;
    const timerUscita = window.setTimeout(
      () => setErroreConteggioInCaricoInUscita(true),
      4800,
    );
    const timerRimozione = window.setTimeout(() => {
      setErroreConteggioInCarico('');
      setErroreConteggioInCaricoInUscita(false);
    }, 5000);
    return () => {
      window.clearTimeout(timerUscita);
      window.clearTimeout(timerRimozione);
    };
  }, [erroreConteggioInCarico]);

  useEffect(() => {
    if (identita.ruolo !== 'NEIGHBOR') {
      return undefined;
    }
    let attivo = true;
    setConteggioInCarico(null);
    setErroreConteggioInCarico('');
    setErroreConteggioInCaricoInUscita(false);
    ottieniRichiesteAssegnate()
      .then((elenco) => {
        if (!attivo) return;
        if (!Array.isArray(elenco)) {
          setErroreConteggioInCarico('Non è stato possibile caricare le richieste in carico.');
          return;
        }
        const conteggio = elenco.filter((richiesta) =>
          STATI_RICHIESTA_IN_CARICO.has(richiesta?.stato),
        ).length;
        setConteggioInCarico(conteggio);
      })
      .catch((erroreCaricamento) => {
        if (attivo) {
          setErroreConteggioInCarico(
            messaggioErroreCaricamentoRichieste(erroreCaricamento),
          );
        }
      });
    return () => { attivo = false; };
  }, [identita.ruolo, vistaNeighbor]);

  if (identita.ruolo === 'COORDINATORE') {
    return (
      <DashboardCoordinatore
        identita={identita}
        dettaglioRuolo={dettaglioRuolo}
        onLogout={onLogout}
        logoutInCorso={logoutInCorso}
        errore={errore}
      />
    );
  }

  function richiestaCreata(risultato) {
    setRichieste((precedenti) => [
      {
        idRichiesta: null,
        codiceRichiesta: risultato.codiceRichiesta,
        stato: risultato.stato,
        descrizione: '',
      },
      ...precedenti,
    ]);
    setConfermaCreazione(risultato.messaggio || 'Richiesta creata con successo.');
    setMostraForm(false);
  }

  const isNeighbor = identita.ruolo === 'NEIGHBOR';

  return (
    <div className={isNeighbor ? 'layout-dashboard layout-dashboard--neighbor' : 'layout-dashboard'}>
      <header className="intestazione-dashboard">
        <a className="marchio" href="#contenuto-principale">
          {isNeighbor
            ? <img className="marchio-logo-mobile" src={logo} alt="NeighborCare" />
            : 'NeighborCare'}
        </a>
        <div className="riepilogo-utente">
          <div className={isNeighbor ? 'neighbor-utente-testo' : undefined}>
            <span>{identita.nome} {identita.cognome}</span>
            <span className="ruolo-utente">{dettaglioRuolo.nome}</span>
          </div>
        </div>
        <button
          className="pulsante-secondario pulsante-logout"
          type="button"
          onClick={onLogout}
          disabled={logoutInCorso}
          aria-label={logoutInCorso ? 'Disconnessione in corso' : 'Esci'}
          title={logoutInCorso ? 'Disconnessione in corso' : 'Esci'}
        >
          <svg
            xmlns="http://www.w3.org/2000/svg"
            width="20"
            height="20"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            strokeWidth="2"
            strokeLinecap="round"
            strokeLinejoin="round"
            aria-hidden="true"
          >
            <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4" />
            <polyline points="16 17 21 12 16 7" />
            <line x1="21" y1="12" x2="9" y2="12" />
          </svg>
          <span className="pulsante-logout-etichetta">
            {logoutInCorso ? 'Uscita in corso…' : 'Esci'}
          </span>
        </button>
        {/* <button
          className="pulsante-secondario"
          type="button"
          onClick={onLogout}
          disabled={logoutInCorso}
        >
          {logoutInCorso ? 'Uscita in corso…' : 'Logout'}
        </button> */}
      </header>
      <div className="corpo-dashboard">
        <NavigazioneRuolo ruolo={dettaglioRuolo.nome} />
        <main className="contenuto-dashboard" id="contenuto-principale" tabIndex="-1">
          {identita.ruolo === 'BENEFICIARIO' && !mostraForm && !richiestaChat && (
            <section className="pannello-richieste" aria-labelledby="titolo-richieste">
              <p className="etichetta">Le mie richieste</p>
              <h1 id="titolo-richieste">Le mie richieste</h1>
              {confermaCreazione && <p role="status">{confermaCreazione}</p>}
              {(errore || erroreRichieste) && (
                <p className="messaggio-errore" role="alert">{errore || erroreRichieste}</p>
              )}
              {richieste.length === 0
                ? <p>Non hai ancora richieste.</p>
                : (
                  <ul className="elenco-richieste">
                    {richieste.map((richiesta, indice) => (
                      <li key={richiesta.idRichiesta ?? richiesta.codiceRichiesta ?? indice}>
                        <div>
                          <strong>{richiesta.codiceRichiesta}</strong>
                          <span>{richiesta.stato}</span>
                        </div>
                        {richiesta.idRichiesta !== null
                          && richiesta.idRichiesta !== undefined
                          && richiesta.stato !== 'IN_ATTESA' && (
                          <button
                            className="pulsante-secondario"
                            type="button"
                            onClick={() => setRichiestaChat(richiesta)}
                          >
                            Apri chat
                          </button>
                        )}
                      </li>
                    ))}
                  </ul>
                )}
              <button
                className="pulsante-primario"
                type="button"
                onClick={() => {
                  setConfermaCreazione('');
                  setMostraForm(true);
                }}
              >
                Crea nuova Richiesta
              </button>
            </section>
          )}
          {identita.ruolo === 'BENEFICIARIO' && mostraForm && (
            <NuovaRichiesta
              onAnnulla={() => setMostraForm(false)}
              onCreata={richiestaCreata}
            />
          )}
          {identita.ruolo === 'BENEFICIARIO' && richiestaChat && (
            <ChatRichiesta
              idRichiesta={richiestaChat.idRichiesta}
              codiceRichiesta={richiestaChat.codiceRichiesta}
              nomeBeneficiario={identita.nome}
              cognomeBeneficiario={identita.cognome}
              bozzaIniziale={bozzeChat[richiestaChat.idRichiesta] || ''}
              onBozzaChange={(bozza) => setBozzeChat((precedenti) => ({
                ...precedenti,
                [richiestaChat.idRichiesta]: bozza,
              }))}
              onChiudi={() => setRichiestaChat(null)}
            />
          )}
          {isNeighbor && errore && (
            <p className="messaggio-errore" role="alert">{errore}</p>
          )}
          {isNeighbor && vistaNeighbor === 'dashboard' && (
            <section
              className="neighbor-dashboard-home"
              id="bacheca-richieste"
              aria-labelledby="titolo-dashboard-neighbor"
            >
              {erroreConteggioInCarico && (
                <p
                  className={`messaggio-errore messaggio-errore--avviso${erroreConteggioInCaricoInUscita
                    ? ' messaggio-errore--avviso-in-uscita'
                    : ''}`}
                  role="alert"
                >
                  {erroreConteggioInCarico}
                </p>
              )}
              <div className="neighbor-benvenuto">
                <span className="neighbor-avatar-grande" aria-hidden="true">
                  {inizialiPersona(identita.nome, identita.cognome)}
                </span>
                <div>
                  <span className="neighbor-saluto">Bentornato/a,</span>
                  <strong className="neighbor-nome-ruolo">
                    {identita.nome} {identita.cognome} ({dettaglioRuolo.nome})
                  </strong>
                </div>
              </div>
              <h1 className="neighbor-titolo-sezione" id="titolo-dashboard-neighbor">
                La tua Dashboard
              </h1>
              <div className="neighbor-azioni-home">
                <button
                  type="button"
                  className="neighbor-card-azione neighbor-card-azione--verde"
                  onClick={() => setVistaNeighbor('bacheca')}
                >
                  <span className="neighbor-card-icona" aria-hidden="true">
                    <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" strokeWidth="2">
                      <rect x="6" y="4" width="12" height="16" rx="2" />
                      <path d="M9 9h6M9 13h6M9 17h4" />
                    </svg>
                  </span>
                  <span className="neighbor-card-testo">
                    <strong>Bacheca Richieste</strong>
                    <span>Trova nuove richieste vicine a te</span>
                  </span>
                </button>
                <button
                  type="button"
                  className="neighbor-card-azione neighbor-card-azione--blu"
                  onClick={() => setVistaNeighbor('in_carico')}
                >
                  <span className="neighbor-card-icona" aria-hidden="true">
                    <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" strokeWidth="2">
                      <circle cx="12" cy="12" r="9" />
                      <path d="m8.5 12.5 2.3 2.3 4.7-4.8" />
                    </svg>
                  </span>
                  <span className="neighbor-card-testo">
                    <strong>Richieste Attive</strong>
                    <span>Gestisci le richieste attive</span>
                  </span>
                  <span
                    className="neighbor-card-conteggio"
                    aria-label={conteggioInCarico === null
                      ? 'Conteggio delle richieste in carico non disponibile'
                      : `${conteggioInCarico} richieste in carico`}
                  >
                    {conteggioInCarico ?? '—'}
                  </span>
                </button>
              </div>
            </section>
          )}
          {isNeighbor && vistaNeighbor !== 'dashboard' && (
            <BachecaRichieste
              identita={identita}
              sezione={vistaNeighbor === 'bacheca' ? 'disponibili' : 'assegnate'}
              onTornaDashboard={() => setVistaNeighbor('dashboard')}
            />
          )}
        </main>
      </div>
    </div>
  );
}

export default DashboardRuolo;
