import { useCallback, useEffect, useState } from 'react';
import DashboardRuolo from './components/DashboardRuolo.jsx';
import PresentazioneRuoli from './components/PresentazioneRuoli';
import LoginPage from './sottosistemi/gestione_utenti/pages/LoginPage.jsx';
import RegistrazioneBeneficiarioPage from './sottosistemi/gestione_utenti/pages/RegistrazioneBeneficiarioPage.jsx';
import RegistrazioneNeighborPage from './sottosistemi/gestione_neighbor/pages/RegistrazioneNeighborPage.jsx';
import { registraNeighbor } from './sottosistemi/gestione_neighbor/services/neighborService.js';
import {
  effettuaLogin,
  effettuaLogout,
  ottieniIdentitaCorrente,
} from './sottosistemi/gestione_utenti/services/autenticazioneService.js';
import { registraBeneficiario } from './sottosistemi/gestione_utenti/services/registrazioneService.js';

const RUOLI_SUPPORTATI = new Set(['BENEFICIARIO', 'NEIGHBOR', 'COORDINATORE']);

function App() {
  const [stato, setStato] = useState('caricamento');
  const [identita, setIdentita] = useState(null);
  const [mostraLogin, setMostraLogin] = useState(false);
  const [mostraRegistrazione, setMostraRegistrazione] = useState(false);
  const [mostraRegistrazioneNeighbor, setMostraRegistrazioneNeighbor] = useState(false);
  const [errore, setErrore] = useState('');
  const [messaggioSuccesso, setMessaggioSuccesso] = useState('');
  const [logoutInCorso, setLogoutInCorso] = useState(false);

  const aggiornaIdentita = useCallback((nuovaIdentita) => {
    if (nuovaIdentita && !RUOLI_SUPPORTATI.has(nuovaIdentita.ruolo)) {
      throw new Error('Il ruolo dell’account non è riconosciuto.');
    }

    setIdentita(nuovaIdentita);
    setStato(nuovaIdentita ? 'autenticato' : 'anonimo');
    setErrore('');
  }, []);

  const caricaIdentita = useCallback(async () => {
    setStato('caricamento');
    setErrore('');
    try {
      aggiornaIdentita(await ottieniIdentitaCorrente());
    } catch (erroreVerifica) {
      if (erroreVerifica?.status === 401) {
        aggiornaIdentita(null);
        return;
      }
      setStato('errore');
      setErrore(
        erroreVerifica instanceof TypeError
          ? 'Errore di rete durante la verifica della sessione. Controlla la connessione e riprova.'
          : 'Non è stato possibile verificare la sessione. Riprova.',
      );
    }
  }, [aggiornaIdentita]);

  useEffect(() => {
    let attivo = true;
    ottieniIdentitaCorrente()
      .then((utente) => {
        if (attivo) {
          aggiornaIdentita(utente);
        }
      })
      .catch((erroreVerifica) => {
        if (attivo) {
          if (erroreVerifica?.status === 401) {
            aggiornaIdentita(null);
            return;
          }
          setStato('errore');
          setErrore(
            erroreVerifica instanceof TypeError
              ? 'Errore di rete durante la verifica della sessione. Controlla la connessione e riprova.'
              : 'Non è stato possibile verificare la sessione. Riprova.',
          );
        }
      });

    return () => {
      attivo = false;
    };
  }, [aggiornaIdentita]);

  async function gestisciLogin(credenziali) {
    setMessaggioSuccesso('');
    try {
      const utente = await effettuaLogin(credenziali);
      aggiornaIdentita(utente);
      setMostraLogin(false);
    } catch (erroreLogin) {
      if (erroreLogin?.status === 401) {
        setErrore('Email o password non validi.');
      } else if (erroreLogin?.status === 403) {
        setErrore('Il tuo account o ruolo non è autorizzato ad accedere.');
      } else if (erroreLogin instanceof TypeError) {
        setErrore('Errore di rete durante l’accesso. Controlla la connessione e riprova.');
      } else {
        setErrore('Accesso non riuscito. Riprova tra poco.');
      }
    }
  }

  async function gestisciRegistrazione(dati) {
    setErrore('');
    try {
      const utente = await registraBeneficiario(dati);
      aggiornaIdentita(utente);
      setMostraRegistrazione(false);
      setMostraLogin(false);
    } catch (erroreRegistrazione) {
      if (erroreRegistrazione?.status === 409) {
        setErrore('Questo indirizzo email è già registrato.');
      } else if (erroreRegistrazione?.status === 400) {
        setErrore('I dati non sono validi. Controlla i campi e la comunità selezionata.');
      } else if (erroreRegistrazione instanceof TypeError) {
        setErrore('Errore di rete durante la registrazione. Controlla la connessione e riprova.');
      } else {
        setErrore('Registrazione non riuscita. Riprova tra poco.');
      }
    }
  }

  async function gestisciRegistrazioneNeighbor(dati) {
    setErrore('');
    try {
      await registraNeighbor(dati);
      setMostraRegistrazioneNeighbor(false);
      setMostraLogin(true);
      setMessaggioSuccesso(
        'Registrazione completata. Il profilo Neighbor è in attesa della verifica del Coordinatore.',
      );
    } catch (erroreRegistrazione) {
      if (erroreRegistrazione?.status === 409) {
        setErrore('Questo indirizzo email è già registrato.');
      } else if (erroreRegistrazione?.status === 400 || erroreRegistrazione?.status === 413) {
        setErrore('I dati o il documento non sono validi. Controlla i campi e il PDF selezionato.');
      } else if (erroreRegistrazione instanceof TypeError) {
        setErrore('Errore di rete durante la registrazione. Controlla la connessione e riprova.');
      } else {
        setErrore('Registrazione non riuscita. Riprova tra poco.');
      }
    }
  }

  async function gestisciLogout() {
    setLogoutInCorso(true);
    setErrore('');
    try {
      await effettuaLogout();
      aggiornaIdentita(null);
      setMostraLogin(false);
    } catch (erroreLogout) {
      setErrore(
        erroreLogout instanceof TypeError
          ? 'Errore di rete durante la disconnessione. Controlla la connessione e riprova.'
          : 'Non è stato possibile completare la disconnessione. Riprova.',
      );
    } finally {
      setLogoutInCorso(false);
    }
  }

  if (stato === 'autenticato') {
    return (
      <DashboardRuolo
        identita={identita}
        onLogout={gestisciLogout}
        logoutInCorso={logoutInCorso}
        errore={errore}
      />
    );
  }

  if (mostraLogin) {
    return (
      <LoginPage
        onLogin={gestisciLogin}
        onRegister={() => {
          setErrore('');
          setMessaggioSuccesso('');
          setMostraLogin(false);
          setMostraRegistrazione(true);
        }}
        onRegisterNeighbor={() => {
          setErrore('');
          setMessaggioSuccesso('');
          setMostraLogin(false);
          setMostraRegistrazioneNeighbor(true);
        }}
        onBack={() => {
          setMostraLogin(false);
          setErrore('');
        }}
        errore={errore}
        messaggioSuccesso={messaggioSuccesso}
      />
    );
  }

  if (mostraRegistrazioneNeighbor) {
    return (
      <RegistrazioneNeighborPage
        onRegistrazione={gestisciRegistrazioneNeighbor}
        onClearError={() => setErrore('')}
        onLogin={() => {
          setErrore('');
          setMostraRegistrazioneNeighbor(false);
          setMostraLogin(true);
        }}
        errore={errore}
      />
    );
  }

  if (mostraRegistrazione) {
    return (
      <RegistrazioneBeneficiarioPage
        onRegistrazione={gestisciRegistrazione}
        onClearError={() => setErrore('')}
        onLogin={() => {
          setErrore('');
          setMostraRegistrazione(false);
          setMostraLogin(true);
        }}
        errore={errore}
      />
    );
  }

  return (
    <main className="pagina-iniziale">
      {stato === 'caricamento' && (
        <p className="stato-sessione" role="status">Verifica della sessione…</p>
      )}
      {stato === 'errore' && (
        <div className="stato-sessione">
          <p className="messaggio-errore" role="alert">{errore}</p>
          <button className="pulsante-secondario" type="button" onClick={caricaIdentita}>
            Riprova
          </button>
        </div>
      )}
      <section className="scheda-benvenuto" aria-labelledby="titolo">
        <p className="etichetta">NeighborCare</p>
        <h1 id="titolo">Il vicinato, un aiuto alla volta.</h1>
        <p className="descrizione-benvenuto">
          La piattaforma per coordinare commissioni di vicinato non sanitarie.
        </p>
        <button
          className="pulsante-primario"
          type="button"
          disabled={stato !== 'anonimo'}
          onClick={() => {
            setErrore('');
            setMostraLogin(true);
          }}
        >
          {stato === 'caricamento' ? 'Verifica in corso…' : 'Accedi'}
        </button>
      </section>
      <PresentazioneRuoli />
    </main>
  );
}

export default App;
