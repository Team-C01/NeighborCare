import { useEffect, useState } from 'react';
import {
  attivaNeighbor,
  ottieniNeighborsInAttesa,
  ottieniProfiloNeighbor,
  rifiutaNeighbor,
} from '../services/neighborService.js';
import './elenco-neighbor-in-attesa.css';

function messaggioErrore(errore, contesto) {
  if (errore?.status === 403) {
    return 'Non sei autorizzato a gestire i Neighbor di questa comunità.';
  }
  if (errore?.status === 404) {
    return 'Il profilo selezionato non è più disponibile tra quelli in attesa.';
  }
  if (errore?.status === 409) {
    return 'Il Neighbor non è più in attesa. Aggiorna l’elenco e riprova.';
  }
  if (errore instanceof TypeError) {
    return `Errore di rete ${contesto}. Controlla la connessione e riprova.`;
  }
  return `Impossibile ${contesto}. Riprova.`;
}

function tipoImmagine(base64) {
  if (base64.startsWith('iVBORw0KGgo')) return 'image/png';
  if (base64.startsWith('/9j/')) return 'image/jpeg';
  if (base64.startsWith('R0lGOD')) return 'image/gif';
  if (base64.startsWith('UklGR')) return 'image/webp';
  return null;
}

function ElencoNeighborInAttesa() {
  const [neighbors, setNeighbors] = useState([]);
  const [caricamento, setCaricamento] = useState(true);
  const [erroreElenco, setErroreElenco] = useState('');
  const [codiceSelezionato, setCodiceSelezionato] = useState(null);
  const [profilo, setProfilo] = useState(null);
  const [caricamentoProfilo, setCaricamentoProfilo] = useState(false);
  const [erroreProfilo, setErroreProfilo] = useState('');
  const [tentativoProfilo, setTentativoProfilo] = useState(0);
  const [azioneConferma, setAzioneConferma] = useState(null);
  const [azioneInCorso, setAzioneInCorso] = useState(false);
  const [messaggio, setMessaggio] = useState('');
  const [erroreAzione, setErroreAzione] = useState(false);

  async function caricaNeighbors() {
    setCaricamento(true);
    setErroreElenco('');
    try {
      const aggiornati = await ottieniNeighborsInAttesa();
      setNeighbors(aggiornati);
      if (codiceSelezionato
        && !aggiornati.some((neighbor) => neighbor.codiceNeighbor === codiceSelezionato)) {
        setCodiceSelezionato(null);
        setProfilo(null);
        setAzioneConferma(null);
      }
    } catch (errore) {
      setErroreElenco(messaggioErrore(errore, 'caricare l’elenco'));
    } finally {
      setCaricamento(false);
    }
  }

  useEffect(() => {
    let attivo = true;
    ottieniNeighborsInAttesa()
      .then((risultato) => {
        if (attivo) setNeighbors(risultato);
      })
      .catch((errore) => {
        if (attivo) setErroreElenco(messaggioErrore(errore, 'caricare l’elenco'));
      })
      .finally(() => {
        if (attivo) setCaricamento(false);
      });

    return () => {
      attivo = false;
    };
  }, []);

  useEffect(() => {
    if (!codiceSelezionato) return undefined;
    let attivo = true;
    ottieniProfiloNeighbor(codiceSelezionato)
      .then((risultato) => {
        if (attivo) setProfilo(risultato);
      })
      .catch((errore) => {
        if (attivo) setErroreProfilo(messaggioErrore(errore, 'caricare i dettagli'));
      })
      .finally(() => {
        if (attivo) setCaricamentoProfilo(false);
      });

    return () => {
      attivo = false;
    };
  }, [codiceSelezionato, tentativoProfilo]);

  function selezionaNeighbor(codiceNeighbor) {
    if (codiceNeighbor === codiceSelezionato) return;
    setMessaggio('');
    setErroreAzione(false);
    setAzioneConferma(null);
    setProfilo(null);
    setErroreProfilo('');
    setCaricamentoProfilo(true);
    setCodiceSelezionato(codiceNeighbor);
  }

  async function eseguiAzione() {
    if (!profilo || !azioneConferma || azioneInCorso) return;
    setAzioneInCorso(true);
    setMessaggio('');
    setErroreAzione(false);
    try {
      if (azioneConferma === 'verifica') {
        await attivaNeighbor(profilo.codiceNeighbor);
      } else {
        await rifiutaNeighbor(profilo.codiceNeighbor);
      }
      setNeighbors((elenco) => elenco.filter(
        (neighbor) => neighbor.codiceNeighbor !== profilo.codiceNeighbor,
      ));
      setCodiceSelezionato(null);
      setProfilo(null);
      setAzioneConferma(null);
      setMessaggio(
        azioneConferma === 'verifica'
          ? 'Account del Neighbor attivato e impostato su Verificato con successo'
          : 'Rifiuto registrato. Il Neighbor è stato rimosso dall’elenco.',
      );
    } catch (errore) {
      setMessaggio(messaggioErrore(errore, 'aggiornare lo stato del Neighbor'));
      setErroreAzione(true);
    } finally {
      setAzioneInCorso(false);
    }
  }

  const immagineDocumento = profilo?.immagineDocumento
    ? tipoImmagine(profilo.immagineDocumento)
    : null;

  return (
    <section className="elenco-neighbor" aria-labelledby="titolo-neighbor-in-attesa">
      <h2 id="titolo-neighbor-in-attesa">Neighbor in attesa di verifica</h2>
      <button
        className="pulsante-secondario"
        type="button"
        disabled={caricamento || azioneInCorso}
        onClick={caricaNeighbors}
      >
        {caricamento ? 'Aggiornamento elenco…' : 'Aggiorna elenco'}
      </button>
      {messaggio && (
        <p
          className={erroreAzione ? 'neighbor-messaggio neighbor-messaggio-errore' : 'neighbor-messaggio'}
          role={erroreAzione ? 'alert' : 'status'}
        >
          {messaggio}
        </p>
      )}

      {caricamento && <p role="status">Caricamento dell’elenco…</p>}
      {erroreElenco && (
        <div className="neighbor-errore" role="alert">
          <p>{erroreElenco}</p>
          <button className="pulsante-secondario" type="button" onClick={caricaNeighbors}>
            Riprova
          </button>
        </div>
      )}
      {!caricamento && !erroreElenco && neighbors.length === 0 && (
        <p>Non ci sono Neighbor in attesa di verifica.</p>
      )}

      {!erroreElenco && neighbors.length > 0 && (
        <div className="neighbor-layout">
          <ul className="neighbor-elenco" aria-label="Neighbor in attesa">
            {neighbors.map((neighbor) => (
              <li key={neighbor.codiceNeighbor}>
                <button
                  type="button"
                  className="neighbor-selezione"
                  disabled={azioneInCorso}
                  aria-current={codiceSelezionato === neighbor.codiceNeighbor ? 'true' : undefined}
                  onClick={() => selezionaNeighbor(neighbor.codiceNeighbor)}
                >
                  {neighbor.nome} {neighbor.cognome}
                </button>
              </li>
            ))}
          </ul>

          <div className="neighbor-profilo" aria-live="polite">
            {!codiceSelezionato && <p>Seleziona un Neighbor per visualizzarne il profilo.</p>}
            {caricamentoProfilo && <p role="status">Caricamento del profilo…</p>}
            {erroreProfilo && (
              <div className="neighbor-errore" role="alert">
                <p>{erroreProfilo}</p>
                <button
                  className="pulsante-secondario"
                  type="button"
                  onClick={() => {
                    setCaricamentoProfilo(true);
                    setErroreProfilo('');
                    setTentativoProfilo((tentativo) => tentativo + 1);
                  }}
                >
                  Riprova
                </button>
              </div>
            )}
            {profilo && (
              <div>
                <h3>{profilo.nome} {profilo.cognome}</h3>
                <dl>
                  <div><dt>Codice Neighbor</dt><dd>{profilo.codiceNeighbor}</dd></div>
                  <div><dt>Data di nascita</dt><dd>{profilo.dataNascita || 'Non indicata'}</dd></div>
                  <div><dt>Indirizzo</dt><dd>{profilo.indirizzo || 'Non indicato'}</dd></div>
                  <div><dt>Email</dt><dd>{profilo.email}</dd></div>
                  <div><dt>Tipo documento</dt><dd>{profilo.tipoDocumento || 'Non indicato'}</dd></div>
                  <div><dt>Codice documento</dt><dd>{profilo.codiceDocumento || 'Non indicato'}</dd></div>
                </dl>
                {immagineDocumento && (
                  <img
                    className="neighbor-immagine-documento"
                    src={`data:${immagineDocumento};base64,${profilo.immagineDocumento}`}
                    alt={`Documento di identità di ${profilo.nome} ${profilo.cognome}`}
                  />
                )}
                {profilo.immagineDocumento && !immagineDocumento && (
                  <p role="status">Anteprima del documento non disponibile nel formato ricevuto.</p>
                )}
                {!profilo.immagineDocumento && <p>Immagine del documento non disponibile.</p>}

                {!azioneConferma && (
                  <div className="neighbor-azioni">
                    <button
                      className="pulsante-primario"
                      type="button"
                      onClick={() => setAzioneConferma('verifica')}
                    >
                      Verifica Neighbor
                    </button>
                    <button
                      className="pulsante-secondario"
                      type="button"
                      onClick={() => setAzioneConferma('rifiuta')}
                    >
                      Rifiuta Neighbor
                    </button>
                  </div>
                )}
                {azioneConferma && (
                  <div className="neighbor-conferma" role="group" aria-label="Conferma operazione">
                    <p>
                      {azioneConferma === 'verifica'
                        ? 'Confermi la partecipazione di questo Neighbor alla comunità?'
                        : 'Confermi il rifiuto della registrazione di questo Neighbor?'}
                    </p>
                    <button
                      className="pulsante-secondario"
                      type="button"
                      disabled={azioneInCorso}
                      onClick={() => setAzioneConferma(null)}
                    >
                      Annulla
                    </button>
                    <button
                      className="pulsante-primario"
                      type="button"
                      disabled={azioneInCorso}
                      onClick={eseguiAzione}
                    >
                      {azioneInCorso
                        ? 'Aggiornamento in corso…'
                        : azioneConferma === 'verifica'
                          ? 'Conferma verifica'
                          : 'Conferma rifiuto'}
                    </button>
                  </div>
                )}
              </div>
            )}
          </div>
        </div>
      )}
    </section>
  );
}

export default ElencoNeighborInAttesa;
