import NavigazioneRuolo from './NavigazioneRuolo.jsx';
import ElencoNeighborInAttesa from '../sottosistemi/gestione_neighbor/pages/ElencoNeighborInAttesa.jsx';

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

function DashboardRuolo({ identita, onLogout, logoutInCorso, errore }) {
  const dettaglioRuolo = RUOLI[identita.ruolo];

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
          <section aria-labelledby="titolo-dashboard">
            <p className="etichetta">{dettaglioRuolo.nome}</p>
            <h1 id="titolo-dashboard">{dettaglioRuolo.titolo}</h1>
            <p>{dettaglioRuolo.descrizione}</p>
            {errore && <p className="messaggio-errore" role="alert">{errore}</p>}
          </section>
          {identita.ruolo === 'COORDINATORE' && <ElencoNeighborInAttesa />}
        </main>
      </div>
    </div>
  );
}

export default DashboardRuolo;
