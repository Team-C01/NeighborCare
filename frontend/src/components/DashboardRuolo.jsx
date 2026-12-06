import { useEffect, useState } from 'react';
import logo from '../assets/images/logo.png';
import NavigazioneRuolo from './NavigazioneRuolo.jsx';
import BachecaRichieste, { ContenutoRiepilogoRichiesta } from '../sottosistemi/gestione_richieste/pages/BachecaRichieste.jsx';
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
const STATI_RICHIESTA_STORICO = new Set(['COMPLETATA', 'ANNULLATA']);

function etichettaStatoBeneficiario(stato) {
  if (stato === 'IN_ATTESA') return 'In attesa';
  if (stato === 'ACCETTATA' || stato === 'RITIRATA' || stato === 'CONSEGNATA') return 'In corso';
  if (stato === 'COMPLETATA') return 'Completata';
  if (stato === 'ANNULLATA') return 'Annullata';
  return stato || 'In attesa';
}

function classeBadgeStatoBeneficiario(stato) {
  if (stato === 'IN_ATTESA') return 'bacheca-badge-stato bacheca-badge-stato--attesa';
  if (stato === 'ACCETTATA' || stato === 'RITIRATA' || stato === 'CONSEGNATA') {
    return 'bacheca-badge-stato bacheca-badge-stato--incorso';
  }
  return 'bacheca-badge-stato';
}

function sottotitoloRichiestaBeneficiario(richiesta) {
  const nomeNeighbor = [richiesta?.nomeNeighbor, richiesta?.cognomeNeighbor]
    .filter(Boolean)
    .join(' ')
    .trim();
  if (richiesta?.stato !== 'IN_ATTESA' && nomeNeighbor) {
    return `Neighbor: ${nomeNeighbor}`;
  }
  const data = richiesta?.dataRitiro || richiesta?.dataConsegna;
  const fascia = richiesta?.fasciaOrariaRitiro || richiesta?.fasciaOrariaConsegna;
  if (data && fascia) return `${data}, ${fascia}`;
  if (data || fascia) return data || fascia;
  return richiesta?.codiceRichiesta || 'Dettagli disponibili';
}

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
  const [vistaBeneficiario, setVistaBeneficiario] = useState('dashboard');
  const [richiestaSelezionata, setRichiestaSelezionata] = useState(null);
  const [modalitaNuovaRichiesta, setModalitaNuovaRichiesta] = useState('manuale');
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
  const isBeneficiario = identita.ruolo === 'BENEFICIARIO';
  const isMobileRole = isNeighbor || isBeneficiario;
  const richiesteAttiveBeneficiario = richieste.filter(
    (richiesta) => !STATI_RICHIESTA_STORICO.has(richiesta?.stato),
  );
  const richiesteStoricoBeneficiario = richieste.filter(
    (richiesta) => STATI_RICHIESTA_STORICO.has(richiesta?.stato),
  );

  function apriNuovaRichiesta(modalita) {
    setConfermaCreazione('');
    setModalitaNuovaRichiesta(modalita);
    setMostraForm(true);
  }

  return (
    <div className={isMobileRole ? 'layout-dashboard layout-dashboard--neighbor' : 'layout-dashboard'}>
      <header className="intestazione-dashboard">
        <a className="marchio" href="#contenuto-principale">
          {isMobileRole
            ? <img className="marchio-logo-mobile" src={logo} alt="NeighborCare" />
            : 'NeighborCare'}
        </a>
        <div className="riepilogo-utente">
          <div className={isMobileRole ? 'neighbor-utente-testo' : undefined}>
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
          {isBeneficiario && !mostraForm && !richiestaChat && vistaBeneficiario === 'dashboard' && (
            <section
              className="neighbor-dashboard-home"
              aria-labelledby="titolo-dashboard-beneficiario"
            >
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
              <h1 className="neighbor-titolo-sezione" id="titolo-dashboard-beneficiario">
                La tua Dashboard
              </h1>
              {confermaCreazione && (
                <p className="messaggio-successo" role="status">{confermaCreazione}</p>
              )}
              {(errore || erroreRichieste) && (
                <p className="messaggio-errore" role="alert">{errore || erroreRichieste}</p>
              )}
              <button
                type="button"
                className="solo-lettori-schermo"
                onClick={() => apriNuovaRichiesta('manuale')}
              >
                Crea nuova Richiesta
              </button>
              <div className="neighbor-azioni-home">
                <button
                  type="button"
                  className="neighbor-card-azione neighbor-card-azione--verde"
                  onClick={() => apriNuovaRichiesta('voce')}
                >
                  <span className="neighbor-card-icona" aria-hidden="true">
                    <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                      <rect x="9" y="3" width="6" height="11" rx="3" />
                      <path d="M5 11a7 7 0 0 0 14 0" />
                      <line x1="12" y1="18" x2="12" y2="21" />
                    </svg>
                  </span>
                  <span className="neighbor-card-testo">
                    <strong>Chiedi a voce</strong>
                    <span>Crea Richiesta a voce</span>
                  </span>
                </button>
                <button
                  type="button"
                  className="neighbor-card-azione neighbor-card-azione--blu"
                  onClick={() => apriNuovaRichiesta('manuale')}
                >
                  <span className="neighbor-card-icona" aria-hidden="true">
                    <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round">
                      <line x1="12" y1="5" x2="12" y2="19" />
                      <line x1="5" y1="12" x2="19" y2="12" />
                    </svg>
                  </span>
                  <span className="neighbor-card-testo">
                    <strong>Nuova richiesta</strong>
                    <span>Compila a mano</span>
                  </span>
                </button>
                <button
                  type="button"
                  className="neighbor-card-azione neighbor-card-azione--chiara-verde"
                  onClick={() => setVistaBeneficiario('richieste')}
                >
                  <span className="neighbor-card-icona" aria-hidden="true">
                    <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                      <rect x="6" y="4" width="12" height="16" rx="2" />
                      <path d="M9 9h6M9 13h6M9 17h4" />
                    </svg>
                  </span>
                  <span className="neighbor-card-testo">
                    <strong>Le mie richieste</strong>
                    <span>Vedi cosa hai chiesto</span>
                  </span>
                </button>
                <button
                  type="button"
                  className="neighbor-card-azione neighbor-card-azione--chiara-blu"
                  onClick={() => setVistaBeneficiario('storico')}
                >
                  <span className="neighbor-card-icona" aria-hidden="true">
                    <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                      <path d="M3 12a9 9 0 1 0 3-6.7L3 8" />
                      <path d="M3 3v5h5" />
                      <path d="M12 7v5l3 2" />
                    </svg>
                  </span>
                  <span className="neighbor-card-testo">
                    <strong>Storico</strong>
                    <span>Le tue vecchie richieste</span>
                  </span>
                </button>
              </div>
            </section>
          )}
          {isBeneficiario && !mostraForm && !richiestaChat && vistaBeneficiario !== 'dashboard' && !richiestaSelezionata && (
            <section className="bacheca-richieste" aria-labelledby="titolo-richieste">
              <header className="bacheca-intestazione">
                <div className="bacheca-barra-titolo">
                  <button
                    type="button"
                    className="bacheca-pulsante-indietro"
                    aria-label="Torna alla Dashboard"
                    onClick={() => setVistaBeneficiario('dashboard')}
                  >
                    <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                      <path d="M15 18l-6-6 6-6" />
                    </svg>
                  </button>
                  <h1 id="titolo-richieste">
                    {vistaBeneficiario === 'storico' ? 'Storico' : 'Le mie richieste'}
                  </h1>
                </div>
                <p className="bacheca-sottotitolo">
                  {vistaBeneficiario === 'storico'
                    ? 'Le tue commissioni concluse o annullate.'
                    : 'Le tue commissioni attualmente attive.'}
                </p>
              </header>
              {confermaCreazione && (
                <p className="messaggio-successo" role="status">{confermaCreazione}</p>
              )}
              {(errore || erroreRichieste) && (
                <p className="messaggio-errore" role="alert">{errore || erroreRichieste}</p>
              )}
              {(vistaBeneficiario === 'storico'
                ? richiesteStoricoBeneficiario
                : richiesteAttiveBeneficiario).length === 0
                ? (
                  <p className="bacheca-stato-vuoto">
                    {vistaBeneficiario === 'storico'
                      ? 'Non hai richieste nello storico.'
                      : 'Non hai ancora richieste attive.'}
                  </p>
                )
                : (
                  <ul className="bacheca-elenco">
                    {(vistaBeneficiario === 'storico'
                      ? richiesteStoricoBeneficiario
                      : richiesteAttiveBeneficiario).map((richiesta, indice) => {
                      const inCorso = richiesta.stato !== 'IN_ATTESA'
                        && !STATI_RICHIESTA_STORICO.has(richiesta.stato);
                      const haChat = richiesta.idRichiesta !== null
                        && richiesta.idRichiesta !== undefined
                        && richiesta.stato !== 'IN_ATTESA';
                      const inizialeNeighbor = richiesta.nomeNeighbor
                        ? inizialiPersona(richiesta.nomeNeighbor, richiesta.cognomeNeighbor || '', 'N')
                        : '';
                      return (
                        <li
                          className={`beneficiario-card-richiesta${inCorso ? ' beneficiario-card-richiesta--attiva' : ''}`}
                          key={richiesta.idRichiesta ?? richiesta.codiceRichiesta ?? indice}
                        >
                          <div className="bacheca-card-assegnata-testa">
                            <span className={classeBadgeStatoBeneficiario(richiesta.stato)}>
                              {etichettaStatoBeneficiario(richiesta.stato)}
                            </span>
                            {inCorso && inizialeNeighbor && (
                              <span className="beneficiario-neighbor-avatar" aria-hidden="true">
                                {inizialeNeighbor}
                              </span>
                            )}
                          </div>
                          <div className="beneficiario-card-corpo">
                            <strong className="beneficiario-card-titolo">
                              {richiesta.tipologiaCommissione || richiesta.codiceRichiesta}
                            </strong>
                            <span className="beneficiario-card-sottotitolo">
                              {sottotitoloRichiestaBeneficiario(richiesta)}
                            </span>
                          </div>
                          <div className="bacheca-card-disponibile-piede">
                            <button
                              className="bacheca-pulsante-dettagli bacheca-pulsante-dettagli--verde"
                              type="button"
                              onClick={() => setRichiestaSelezionata(richiesta)}
                            >
                              {haChat ? 'Vedi dettagli e Chat' : 'Vedi dettagli'}
                            </button>
                          </div>
                        </li>
                      );
                    })}
                  </ul>
                )}
            </section>
          )}
          {isBeneficiario && !mostraForm && !richiestaChat && richiestaSelezionata && (
            <section className="bacheca-richieste bacheca-dettaglio" aria-labelledby="titolo-dettaglio-beneficiario">
              <header className="bacheca-intestazione">
                <div className="bacheca-barra-titolo">
                  <button
                    type="button"
                    className="bacheca-pulsante-indietro"
                    aria-label="Torna all'elenco richieste"
                    onClick={() => setRichiestaSelezionata(null)}
                  >
                    <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                      <path d="M15 18l-6-6 6-6" />
                    </svg>
                  </button>
                  <h1 id="titolo-dettaglio-beneficiario">
                    {vistaBeneficiario === 'storico' ? 'Storico' : 'Le mie richieste'}
                  </h1>
                </div>
                <p className="bacheca-sottotitolo">
                  {vistaBeneficiario === 'storico'
                    ? 'Le tue commissioni concluse o annullate.'
                    : 'Le tue commissioni attualmente attive.'}
                </p>
              </header>
              <h2>Dettagli completi</h2>
              <div className="bacheca-scheda-dettaglio">
                <ContenutoRiepilogoRichiesta
                  richiesta={richiestaSelezionata}
                  oscuraCivico={false}
                  mostraStato
                  mostraNeighbor
                />
              </div>
              {richiestaSelezionata.idRichiesta !== null
                && richiestaSelezionata.idRichiesta !== undefined
                && richiestaSelezionata.stato !== 'IN_ATTESA'
                ? (
                  <div className="bacheca-azioni bacheca-azioni--priorita-positiva">
                    <button
                      className="pulsante-secondario"
                      type="button"
                      onClick={() => setRichiestaSelezionata(null)}
                    >
                      Indietro
                    </button>
                    <button
                      className="pulsante-primario bacheca-pulsante-con-icona"
                      type="button"
                      onClick={() => {
                        const target = richiestaSelezionata;
                        setRichiestaSelezionata(null);
                        setRichiestaChat(target);
                      }}
                    >
                      <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                        <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z" />
                      </svg>
                      Apri chat
                    </button>
                  </div>
                )
                : (
                  <button
                    className="pulsante-secondario bacheca-pulsante-pieno"
                    type="button"
                    onClick={() => setRichiestaSelezionata(null)}
                  >
                    Indietro
                  </button>
                )}
            </section>
          )}
          {isBeneficiario && mostraForm && (
            <NuovaRichiesta
              modalitaIniziale={modalitaNuovaRichiesta}
              onAnnulla={() => setMostraForm(false)}
              onCreata={richiestaCreata}
            />
          )}
          {isBeneficiario && richiestaChat && (
            <ChatRichiesta
              idRichiesta={richiestaChat.idRichiesta}
              codiceRichiesta={richiestaChat.codiceRichiesta}
              nomeNeighbor={richiestaChat.nomeNeighbor}
              cognomeNeighbor={richiestaChat.cognomeNeighbor}
              fallbackInterlocutore="Neighbor"
              fallbackIniziali="NB"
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
