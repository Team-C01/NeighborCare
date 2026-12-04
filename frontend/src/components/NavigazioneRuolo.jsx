function NavigazioneRuolo({ ruolo }) {
  return (
    <nav className="navigazione-ruolo" aria-label={`Navigazione ${ruolo}`}>
      <ul>
        <li>
          <a href="#contenuto-principale" aria-current="page">Dashboard</a>
        </li>
        {ruolo === 'Neighbor' && (
          <li>
            <a href="#bacheca-richieste">Bacheca richieste</a>
          </li>
        )}
      </ul>
    </nav>
  );
}

export default NavigazioneRuolo;
