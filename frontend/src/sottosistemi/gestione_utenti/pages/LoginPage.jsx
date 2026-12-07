import { useState } from 'react';

function LoginPage({ onLogin, onBack, onRegister, onRegisterNeighbor, errore, messaggioSuccesso }) {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [invioInCorso, setInvioInCorso] = useState(false);

  async function gestisciInvio(evento) {
    evento.preventDefault();
    setInvioInCorso(true);
    try {
      await onLogin({ email, password });
    } finally {
      setInvioInCorso(false);
    }
  }

  return (
    <main className="pagina-autenticazione">
      <section className="scheda-autenticazione" aria-labelledby="titolo-login">
        <button className="pulsante-secondario" type="button" onClick={onBack}>
          Torna alla pagina iniziale
        </button>
        <p className="etichetta">NeighborCare</p>
        <h1 id="titolo-login">Accedi</h1>
        <p>Usa le credenziali del tuo account NeighborCare.</p>
        <form className="modulo-login" onSubmit={gestisciInvio}>
          {messaggioSuccesso && <p role="status">{messaggioSuccesso}</p>}
          <label htmlFor="email">Email</label>
          <input
            id="email"
            name="email"
            type="email"
            autoComplete="username"
            value={email}
            onChange={(evento) => setEmail(evento.target.value)}
            required
          />
          <label htmlFor="password">Password</label>
          <input
            id="password"
            name="password"
            type="password"
            autoComplete="current-password"
            value={password}
            onChange={(evento) => setPassword(evento.target.value)}
            required
          />
          {errore && <p className="messaggio-errore" role="alert">{errore}</p>}
          <button className="pulsante-primario" type="submit" disabled={invioInCorso}>
            {invioInCorso ? 'Accesso in corso…' : 'Accedi'}
          </button>
          <button className="pulsante-secondario" type="button" onClick={onRegister}>
            Registrati come Beneficiario
          </button>
          <button className="pulsante-secondario" type="button" onClick={onRegisterNeighbor}>
            Registrati come Neighbor
          </button>
        </form>
      </section>
    </main>
  );
}

export default LoginPage;
