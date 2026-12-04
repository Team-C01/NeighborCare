const VOCI_SECONDARIE_COORDINATORE = [
  {
    id: 'neighbor-attesa',
    etichetta: 'Neighbor in attesa',
    sezioneId: 'sezione-neighbor-in-attesa',
    mostraConteggio: true,
  },
  {
    id: 'neighbor-verificati',
    etichetta: 'Neighbor verificati',
    sezioneId: 'sezione-neighbor-verificati',
  },
];

/**
 * Renderizza la navigazione laterale specifica del ruolo autenticato.
 */
function NavigazioneRuolo({
  ruolo,
  conteggioInAttesa = 0,
  sezioneAttiva = 'contenuto-principale',
  onSelezionaSezione,
}) {
  if (ruolo === 'Coordinatore') {
    return (
      <div className="navigazione-coordinatore-gruppo">
        <p className="menu-etichetta">Menu principale</p>
        <nav className="navigazione-ruolo navigazione-coordinatore" aria-label={`Navigazione ${ruolo}`}>
          <ul>
            <li className="nav-coordinatore-item">
              <a
                href="#contenuto-principale"
                aria-current="page"
                className={
                  sezioneAttiva === 'contenuto-principale'
                    ? 'nav-coordinatore-link nav-coordinatore-attivo'
                    : 'nav-coordinatore-link'
                }
                onClick={() => onSelezionaSezione?.('contenuto-principale')}
              >
                Dashboard
              </a>
            </li>
            {VOCI_SECONDARIE_COORDINATORE.map((voce) => {
              const attiva = sezioneAttiva === voce.sezioneId;
              return (
                <li className="nav-coordinatore-item" key={voce.id}>
                  <button
                    type="button"
                    className={[
                      'nav-coordinatore-voce',
                      voce.mostraConteggio ? 'nav-coordinatore-voce-badge' : '',
                      attiva ? 'nav-coordinatore-voce-attiva' : '',
                    ].filter(Boolean).join(' ')}
                    onClick={() => onSelezionaSezione?.(voce.sezioneId)}
                  >
                    <span>{voce.etichetta}</span>
                    {voce.mostraConteggio && conteggioInAttesa > 0 && (
                      <span className="nav-badge-conteggio" aria-label={`${conteggioInAttesa} in attesa`}>
                        {conteggioInAttesa}
                      </span>
                    )}
                  </button>
                </li>
              );
            })}
          </ul>
        </nav>
      </div>
    );
  }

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
