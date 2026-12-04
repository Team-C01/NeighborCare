import { inizialiPersona } from '../../../utilities/iniziali.js';
import './tabella-neighbors.css';

/**
 * Tabella condivisa per elencare i profili Neighbor con stato e azioni di selezione.
 */
function TabellaNeighbors({
  neighbors,
  codiceSelezionato,
  azioneInCorso,
  ariaLabel,
  intestazioneCard,
  etichettaStato,
  classeStato,
  classePulsanteSelezione,
  etichettaAzione,
  classeAzione = 'pulsante-tabella-dettagli',
  messaggioVuoto = 'Nessun Neighbor disponibile.',
  onSeleziona,
}) {
  return (
    <div className="neighbor-tabella-card">
      {intestazioneCard && (
        <div className="neighbor-tabella-intestazione">
          <h3>{intestazioneCard}</h3>
        </div>
      )}
      <div className="neighbor-tabella-wrapper">
        <table className="neighbor-tabella" aria-label={ariaLabel}>
          <thead>
            <tr>
              <th scope="col">ID Neighbor</th>
              <th scope="col">Nome utente</th>
              <th scope="col">Stato</th>
              <th scope="col" className="neighbor-colonna-azioni">Azioni</th>
            </tr>
          </thead>
          <tbody>
            {neighbors.length === 0 ? (
              <tr>
                <td colSpan={4} className="neighbor-tabella-vuota">
                  {messaggioVuoto}
                </td>
              </tr>
            ) : (
              neighbors.map((neighbor) => {
                const selezionato = codiceSelezionato === neighbor.codiceNeighbor;
                return (
                  <tr
                    key={neighbor.codiceNeighbor}
                    className={selezionato ? 'neighbor-riga-selezionata' : undefined}
                  >
                    <td>
                      <span className="neighbor-codice">{neighbor.codiceNeighbor}</span>
                    </td>
                    <td>
                      <div className="neighbor-utente-cella">
                        <span className="neighbor-avatar" aria-hidden="true">
                          {inizialiPersona(neighbor.nome, neighbor.cognome, 'N')}
                        </span>
                        <button
                          type="button"
                          className={classePulsanteSelezione}
                          disabled={azioneInCorso}
                          aria-current={selezionato ? 'true' : undefined}
                          onClick={() => onSeleziona(neighbor.codiceNeighbor)}
                        >
                          {neighbor.nome} {neighbor.cognome}
                        </button>
                      </div>
                    </td>
                    <td>
                      <span className={`stato-pill ${classeStato}`}>{etichettaStato}</span>
                    </td>
                    <td className="neighbor-tabella-azioni">
                      <button
                        type="button"
                        className={classeAzione}
                        disabled={azioneInCorso}
                        onClick={() => onSeleziona(neighbor.codiceNeighbor)}
                      >
                        {etichettaAzione}
                      </button>
                    </td>
                  </tr>
                );
              })
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export default TabellaNeighbors;
