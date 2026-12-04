function NavigazioneRuolo({ ruolo }) {
  const isNeighbor = ruolo === 'Neighbor';

  return (
    <nav className="navigazione-ruolo" aria-label={`Navigazione ${ruolo}`}>
      <ul>
        <li>
          <a
            href={isNeighbor ? '#bacheca-richieste' : '#contenuto-principale'}
            aria-current="page"
          >
            {isNeighbor ? 'Bacheca richieste' : 'Dashboard'}
          </a>
        </li>
      </ul>
    </nav>
  );
}

export default NavigazioneRuolo;
