import { useEffect, useState } from 'react';
import { cercaComunita } from '../services/registrazioneService.js';

const VALIDATORI = {
  nome: /^[a-zA-ZÀ-ÖØ-öø-ÿ' -]{2,50}$/,
  cognome: /^[a-zA-ZÀ-ÖØ-öø-ÿ' -]{2,50}$/,
  indirizzo: /^[a-zA-Z0-9\/' ,\-]{4,100}$/,
  emailCaratteri: /^[a-zA-Z0-9._+@-]{6,100}$/,
  emailFormato: /^[A-Za-z0-9]+(?:[._+-][A-Za-z0-9]+)*@[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?(?:\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)*\.[A-Za-z]{2,}$/,
  password: /^[a-zA-Z0-9 !"#$%&'()*+,\-./:;<=>?@\x5B\x5C\x5D^_`{|}~]{8,100}$/,
};

function dataMassimaNascita() {
  const oggi = new Date();
  const anno = oggi.getFullYear() - 18;
  const mese = oggi.getMonth();
  const giorno = Math.min(
    oggi.getDate(),
    new Date(anno, mese + 1, 0).getDate(),
  );
  return `${anno}-${String(mese + 1).padStart(2, '0')}-${String(giorno).padStart(2, '0')}`;
}

function validaCampo(nomeCampo, valore) {
  const etichette = {
    nome: 'Il nome',
    cognome: 'Il cognome',
    dataNascita: 'La data di nascita',
    indirizzo: "L'indirizzo",
    email: "L'email",
    password: 'La password',
  };
  if (!valore) {
    return `${etichette[nomeCampo]} è obbligatorio.`;
  }

  const limiti = {
    nome: [2, 50],
    cognome: [2, 50],
    indirizzo: [4, 100],
    email: [6, 100],
    password: [8, 100],
  };
  if (nomeCampo === 'dataNascita') {
    const [anno, mese, giorno] = valore.split('-').map(Number);
    const data = new Date(anno, mese - 1, giorno);
    if (
      Number.isNaN(data.getTime())
      || data.getFullYear() !== anno
      || data.getMonth() !== mese - 1
      || data.getDate() !== giorno
    ) {
      return 'Inserire una data di nascita valida.';
    }
    if (valore < '1900-01-01') {
      return 'La data di nascita deve essere uguale o successiva al 01/01/1900.';
    }
    if (valore > dataMassimaNascita()) {
      return 'La data di nascita deve rispettare il requisito minimo di 18 anni.';
    }
    return '';
  }

  const [minimo, massimo] = limiti[nomeCampo];
  if (valore.length < minimo || valore.length > massimo) {
    const messaggiLunghezza = {
      nome: 'Il nome',
      cognome: 'Il cognome',
      indirizzo: "L'indirizzo",
      email: "L'email",
      password: 'La password',
    };
    return `${messaggiLunghezza[nomeCampo]} deve contenere da ${minimo} a ${massimo} caratteri.`;
  }
  const pattern = nomeCampo === 'email'
    ? VALIDATORI.emailCaratteri
    : VALIDATORI[nomeCampo];
  if (!pattern.test(valore)) {
    return `${etichette[nomeCampo]} contiene caratteri non consentiti.`;
  }
  if (nomeCampo === 'email' && !VALIDATORI.emailFormato.test(valore)) {
    return 'Inserire un indirizzo email valido.';
  }
  return '';
}

function RegistrazioneBeneficiarioPage({ onRegistrazione, onLogin, onClearError, errore }) {
  const [dati, setDati] = useState({
    nome: '',
    cognome: '',
    dataNascita: '',
    indirizzo: '',
    email: '',
    password: '',
  });
  const [queryComunita, setQueryComunita] = useState('');
  const [comunita, setComunita] = useState([]);
  const [comunitaSelezionata, setComunitaSelezionata] = useState(null);
  const [erroreRicerca, setErroreRicerca] = useState('');
  const [ricercaInCorso, setRicercaInCorso] = useState(false);
  const [invioInCorso, setInvioInCorso] = useState(false);
  const [erroriCampi, setErroriCampi] = useState({});

  useEffect(() => {
    if (!queryComunita.trim()) {
      setComunita([]);
      setErroreRicerca('');
      setRicercaInCorso(false);
      return undefined;
    }

    let attiva = true;
    const timer = window.setTimeout(() => {
      setRicercaInCorso(true);
      cercaComunita(queryComunita)
        .then((risultati) => {
          if (attiva) {
            setComunita(risultati);
            setErroreRicerca('');
          }
        })
        .catch(() => {
          if (attiva) {
            setComunita([]);
            setErroreRicerca('Ricerca delle comunità non riuscita. Riprova.');
          }
        })
        .finally(() => {
          if (attiva) setRicercaInCorso(false);
        });
    }, 250);

    return () => {
      attiva = false;
      window.clearTimeout(timer);
    };
  }, [queryComunita]);

  function aggiornaCampo(evento) {
    const { name, value } = evento.target;
    setDati((precedenti) => ({ ...precedenti, [name]: value }));
    onClearError();
    setErroriCampi((precedenti) => ({
      ...precedenti,
      [name]: validaCampo(name, value),
    }));
  }

  async function gestisciInvio(evento) {
    evento.preventDefault();
    const nuoviErrori = Object.fromEntries(
      Object.entries(dati).map(([nomeCampo, valore]) => [
        nomeCampo,
        validaCampo(nomeCampo, valore),
      ]),
    );
    if (Object.values(nuoviErrori).some(Boolean)) {
      setErroriCampi(nuoviErrori);
      return;
    }
    if (!comunitaSelezionata) {
      setErroreRicerca('Seleziona una comunità dai risultati della ricerca.');
      return;
    }

    setInvioInCorso(true);
    try {
      await onRegistrazione({
        ...dati,
        idComunita: comunitaSelezionata.idComunita,
      });
    } finally {
      setInvioInCorso(false);
    }
  }

  return (
    <main className="pagina-autenticazione">
      <section className="scheda-autenticazione scheda-registrazione" aria-labelledby="titolo-registrazione">
        <button className="pulsante-secondario" type="button" onClick={onLogin}>
          Torna ad Accedi
        </button>
        <p className="etichetta">NeighborCare</p>
        <h1 id="titolo-registrazione">Registrati come Beneficiario</h1>
        <p>Inserisci i tuoi dati e scegli la comunità di riferimento.</p>
        <form className="modulo-registrazione" noValidate onSubmit={gestisciInvio}>
          <label htmlFor="nome">Nome</label>
          <input
            id="nome"
            name="nome"
            autoComplete="given-name"
            placeholder="Es. Mario"
            value={dati.nome}
            onChange={aggiornaCampo}
            aria-invalid={Boolean(erroriCampi.nome)}
            aria-describedby={erroriCampi.nome ? 'errore-nome' : undefined}
          />
          {erroriCampi.nome && <p className="messaggio-errore" id="errore-nome" role="alert">{erroriCampi.nome}</p>}
          <label htmlFor="cognome">Cognome</label>
          <input
            id="cognome"
            name="cognome"
            autoComplete="family-name"
            placeholder="Es. Rossi"
            value={dati.cognome}
            onChange={aggiornaCampo}
            aria-invalid={Boolean(erroriCampi.cognome)}
            aria-describedby={erroriCampi.cognome ? 'errore-cognome' : undefined}
          />
          {erroriCampi.cognome && <p className="messaggio-errore" id="errore-cognome" role="alert">{erroriCampi.cognome}</p>}
          <label htmlFor="dataNascita">Data di nascita</label>
          <div className="campo-data-nascita">
            <input
              id="dataNascita"
              name="dataNascita"
              type="date"
              autoComplete="bday"
              value={dati.dataNascita}
              onChange={aggiornaCampo}
              aria-invalid={Boolean(erroriCampi.dataNascita)}
              aria-describedby={erroriCampi.dataNascita ? 'errore-dataNascita' : undefined}
            />
            {!dati.dataNascita && (
              <span className="campo-data-nascita-placeholder" aria-hidden="true">

              </span>
            )}
          </div>
          {erroriCampi.dataNascita && <p className="messaggio-errore" id="errore-dataNascita" role="alert">{erroriCampi.dataNascita}</p>}
          <label htmlFor="indirizzo">Indirizzo</label>
          <input
            id="indirizzo"
            name="indirizzo"
            autoComplete="street-address"
            placeholder="Es. Via Roma 26, Salerno"
            value={dati.indirizzo}
            onChange={aggiornaCampo}
            aria-invalid={Boolean(erroriCampi.indirizzo)}
            aria-describedby={erroriCampi.indirizzo ? 'errore-indirizzo' : undefined}
          />
          {erroriCampi.indirizzo && <p className="messaggio-errore" id="errore-indirizzo" role="alert">{erroriCampi.indirizzo}</p>}
          <label htmlFor="email-registrazione">Email</label>
          <input
            id="email-registrazione"
            name="email"
            type="email"
            autoComplete="email"
            placeholder="Es. nome@dominio.it"
            value={dati.email}
            onChange={aggiornaCampo}
            aria-invalid={Boolean(erroriCampi.email)}
            aria-describedby={erroriCampi.email ? 'errore-email' : undefined}
          />
          {(erroriCampi.email || errore === 'Questo indirizzo email è già registrato.') && (
            <p className="messaggio-errore" id="errore-email" role="alert">
              {erroriCampi.email || errore}
            </p>
          )}
          <label htmlFor="password-registrazione">Password</label>
          <input
            id="password-registrazione"
            name="password"
            type="password"
            autoComplete="new-password"
            placeholder="Inserisci la tua password"
            value={dati.password}
            onChange={aggiornaCampo}
            aria-invalid={Boolean(erroriCampi.password)}
            aria-describedby={erroriCampi.password ? 'errore-password' : undefined}
          />
          {erroriCampi.password && <p className="messaggio-errore" id="errore-password" role="alert">{erroriCampi.password}</p>}
          <label htmlFor="ricerca-comunita">Comunità</label>
          <input
            id="ricerca-comunita"
            type="search"
            role="combobox"
            maxLength="100"
            aria-autocomplete="list"
            aria-expanded={comunita.length > 0}
            aria-controls="risultati-comunita"
            autoComplete="off"
            value={comunitaSelezionata
              ? `${comunitaSelezionata.nome} (C.: ${comunitaSelezionata.nomeCoordinatore} ${comunitaSelezionata.cognomeCoordinatore})`
              : queryComunita}
            onChange={(evento) => {
              setComunitaSelezionata(null);
              setComunita([]);
              setRicercaInCorso(false);
              setQueryComunita(evento.target.value);
              setErroreRicerca('');
            }}
            placeholder="Cerca per comunità o Coordinatore"
            required
          />
          {ricercaInCorso && <p role="status">Ricerca comunità in corso…</p>}
          {erroreRicerca && <p className="messaggio-errore" role="alert">{erroreRicerca}</p>}
          {!ricercaInCorso && queryComunita.trim() && comunita.length === 0 && !erroreRicerca && (
            <p role="status">Nessuna comunità trovata.</p>
          )}
          {comunita.length > 0 && (
            <ul className="risultati-comunita" id="risultati-comunita" role="listbox" aria-label="Comunità disponibili">
              {comunita.map((risultato) => (
                <li key={risultato.idComunita}>
                  <button
                    className="opzione-comunita"
                    type="button"
                    role="option"
                    aria-selected={false}
                    onClick={() => {
                      setComunitaSelezionata(risultato);
                      setQueryComunita('');
                      setComunita([]);
                      setErroreRicerca('');
                    }}
                  >
                    {risultato.nome} (C.: {risultato.nomeCoordinatore} {risultato.cognomeCoordinatore})
                  </button>
                </li>
              ))}
            </ul>
          )}
          {comunitaSelezionata && (
            <p role="status">
              Comunità selezionata: {comunitaSelezionata.nome} (C.: {comunitaSelezionata.nomeCoordinatore} {comunitaSelezionata.cognomeCoordinatore})
            </p>
          )}
          {errore && errore !== 'Questo indirizzo email è già registrato.' && (
            <p className="messaggio-errore" role="alert">{errore}</p>
          )}
          <button className="pulsante-primario" type="submit" disabled={invioInCorso}>
            {invioInCorso ? 'Registrazione in corso…' : 'Registrati'}
          </button>
        </form>
      </section>
    </main>
  );
}

export default RegistrazioneBeneficiarioPage;
