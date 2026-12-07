import { useState } from 'react';
import SelettoreComunita from '../../../components/SelettoreComunita.jsx';
import { validaCampo } from '../../../utilities/validazioneRegistrazione.js';

function RegistrazioneBeneficiarioPage({ onRegistrazione, onLogin, onClearError, errore }) {
  const [dati, setDati] = useState({
    nome: '',
    cognome: '',
    dataNascita: '',
    indirizzo: '',
    email: '',
    password: '',
  });
  const [comunitaSelezionata, setComunitaSelezionata] = useState(null);
  const [erroreSelezioneComunita, setErroreSelezioneComunita] = useState('');
  const [invioInCorso, setInvioInCorso] = useState(false);
  const [erroriCampi, setErroriCampi] = useState({});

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
      setErroreSelezioneComunita('Seleziona una comunità dai risultati della ricerca.');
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
          <SelettoreComunita
            comunitaSelezionata={comunitaSelezionata}
            onSeleziona={(selezione) => {
              setComunitaSelezionata(selezione);
              setErroreSelezioneComunita('');
            }}
            onClearError={() => setErroreSelezioneComunita('')}
          />
          {erroreSelezioneComunita && (
            <p className="messaggio-errore" role="alert">{erroreSelezioneComunita}</p>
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
