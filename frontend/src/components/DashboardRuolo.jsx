import { useEffect, useState } from 'react';
import NavigazioneRuolo from './NavigazioneRuolo.jsx';
import BachecaRichieste from '../sottosistemi/gestione_richieste/pages/BachecaRichieste.jsx';
import NuovaRichiesta from '../sottosistemi/gestione_richieste/pages/NuovaRichiesta.jsx';
import { ottieniRichiesteMie } from '../sottosistemi/gestione_richieste/services/richiestaService.js';
import ElencoNeighborInAttesa from '../sottosistemi/gestione_neighbor/pages/ElencoNeighborInAttesa.jsx';
import ElencoNeighborVerificati from '../sottosistemi/gestione_neighbor/pages/ElencoNeighborVerificati.jsx';
import ChatRichiesta from '../sottosistemi/gestione_comunicazione/pages/ChatRichiesta.jsx';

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

function DashboardRuolo({ identita, onLogout, logoutInCorso, errore }) {
  const dettaglioRuolo = RUOLI[identita.ruolo];
  const [mostraForm, setMostraForm] = useState(false);
  const [richieste, setRichieste] = useState([]);
  const [erroreRichieste, setErroreRichieste] = useState('');
  const [confermaCreazione, setConfermaCreazione] = useState('');
  const [richiestaChat, setRichiestaChat] = useState(null);
  const [bozzeChat, setBozzeChat] = useState({});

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

  return (
    <div className="layout-dashboard">
      <header className="intestazione-dashboard">
        <a className="marchio" href="#contenuto-principale">NeighborCare</a>
        <div className="riepilogo-utente">
          <span>{identita.nome} {identita.cognome}</span>
          <span className="ruolo-utente">{dettaglioRuolo.nome}</span>
        </div>
        <button
          className="pulsante-secondario"
          type="button"
          onClick={onLogout}
          disabled={logoutInCorso}
        >
          {logoutInCorso ? 'Uscita in corso…' : 'Esci'}
        </button>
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
              bozzaIniziale={bozzeChat[richiestaChat.idRichiesta] || ''}
              onBozzaChange={(bozza) => setBozzeChat((precedenti) => ({
                ...precedenti,
                [richiestaChat.idRichiesta]: bozza,
              }))}
              onChiudi={() => setRichiestaChat(null)}
            />
          )}
          {identita.ruolo === 'NEIGHBOR' && errore && (
            <p className="messaggio-errore" role="alert">{errore}</p>
          )}
          {identita.ruolo === 'NEIGHBOR' && <BachecaRichieste identita={identita} />}
          {identita.ruolo === 'COORDINATORE' && (
            <section aria-labelledby="titolo-dashboard">
              <p className="etichetta">{dettaglioRuolo.nome}</p>
              <h1 id="titolo-dashboard">{dettaglioRuolo.titolo}</h1>
              <p>{dettaglioRuolo.descrizione}</p>
              {errore && <p className="messaggio-errore" role="alert">{errore}</p>}
            </section>
          )}
          {identita.ruolo === 'COORDINATORE' && <ElencoNeighborInAttesa />}
          {identita.ruolo === 'COORDINATORE' && <ElencoNeighborVerificati />}
        </main>
      </div>
    </div>
  );
}

export default DashboardRuolo;
