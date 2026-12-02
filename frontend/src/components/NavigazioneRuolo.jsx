function NavigazioneRuolo({ ruolo }) {
  return (
    <nav className="navigazione-ruolo" aria-label={`Navigazione ${ruolo}`}>
      <ul>
        <li>
          <a href="#contenuto-principale" aria-current="page">Dashboard</a>
        </li>
      </ul>
    </nav>
  );
}

export default NavigazioneRuolo;
