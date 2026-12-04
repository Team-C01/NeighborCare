import { useEffect, useMemo, useState } from 'react';
import TabellaNeighbors from '../components/TabellaNeighbors.jsx';
import {
  disattivaNeighbor,
  ottieniNeighborsVerificati,
  ottieniProfiloNeighborVerificato,
} from '../services/neighborService.js';
import './elenco-neighbor-verificati.css';

function messaggioErrore(errore, azione) {
  if (errore?.status === 401) {
    return 'La sessione non è più valida. Accedi di nuovo.';
  }
  if (errore?.status === 403) {
    return 'Non sei autorizzato a gestire i Neighbor di questa comunità.';
  }
  if (errore?.status === 404) {
    return 'Il profilo selezionato non è più disponibile tra i Neighbor verificati.';
  }
  if (errore?.status === 409) {
    return 'Il Neighbor è già stato disattivato oppure ha una richiesta in carico. Aggiorna l’elenco e riprova.';
  }
  if (errore?.status === 400) {
    return 'Motivo o note non validi. Controlla i campi e riprova.';
  }
  if (errore instanceof TypeError) {
    return `Errore di rete durante ${azione}. Controlla la connessione e riprova.`;
  }
  return `Impossibile ${azione}. Riprova.`;
}

function ElencoNeighborVerificati() {
  const [neighbors, setNeighbors] = useState([]);
  const [filtro, setFiltro] = useState('');
  const [caricamento, setCaricamento] = useState(true);
  const [erroreElenco, setErroreElenco] = useState('');
  const [codiceSelezionato, setCodiceSelezionato] = useState('');
  const [profilo, setProfilo] = useState(null);
  const [caricamentoProfilo, setCaricamentoProfilo] = useState(false);
  const [erroreProfilo, setErroreProfilo] = useState('');
  const [motivoDisattivazione, setMotivoDisattivazione] = useState('');
  const [note, setNote] = useState('');
  const [azioneInCorso, setAzioneInCorso] = useState(false);
  const [messaggio, setMessaggio] = useState('');
  const [erroreAzione, setErroreAzione] = useState(false);

  async function caricaNeighbors() {
    setCaricamento(true);
    setErroreElenco('');
    try {
      const elenco = await ottieniNeighborsVerificati();
      setNeighbors(elenco);
      if (codiceSelezionato
        && !elenco.some((neighbor) => neighbor.codiceNeighbor === codiceSelezionato)) {
        setCodiceSelezionato('');
        setProfilo(null);
      }
    } catch (errore) {
      setErroreElenco(messaggioErrore(errore, 'caricare l’elenco'));
    } finally {
      setCaricamento(false);
    }
  }

  useEffect(() => {
    let attivo = true;
    ottieniNeighborsVerificati()
      .then((elenco) => {
        if (attivo) setNeighbors(elenco);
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
    setCaricamentoProfilo(true);
    setProfilo(null);
    setErroreProfilo('');
    ottieniProfiloNeighborVerificato(codiceSelezionato)
      .then((risultato) => {
        if (attivo) setProfilo(risultato);
      })
      .catch((errore) => {
        if (attivo) setErroreProfilo(messaggioErrore(errore, 'caricare il profilo'));
      })
      .finally(() => {
        if (attivo) setCaricamentoProfilo(false);
      });

    return () => {
      attivo = false;
    };
  }, [codiceSelezionato]);

  const neighborsFiltrati = useMemo(() => {
    const testoFiltro = filtro.trim().toLocaleLowerCase('it');
    if (!testoFiltro) return neighbors;
    return neighbors.filter((neighbor) => (
      `${neighbor.nome} ${neighbor.cognome} ${neighbor.codiceNeighbor}`
        .toLocaleLowerCase('it')
        .includes(testoFiltro)
    ));
  }, [filtro, neighbors]);

  function selezionaNeighbor(codiceNeighbor) {
    setCodiceSelezionato(codiceNeighbor);
    setMotivoDisattivazione('');
    setNote('');
    setMessaggio('');
    setErroreAzione(false);
  }

  async function confermaDisattivazione(evento) {
    evento.preventDefault();
    if (!profilo || !motivoDisattivazione || azioneInCorso) return;

    setAzioneInCorso(true);
    setMessaggio('');
    setErroreAzione(false);
    try {
      await disattivaNeighbor(profilo.codiceNeighbor, { motivoDisattivazione, note });
      setNeighbors((elenco) => elenco.filter(
        (neighbor) => neighbor.codiceNeighbor !== profilo.codiceNeighbor,
      ));
      setCodiceSelezionato('');
      setProfilo(null);
      setMotivoDisattivazione('');
      setNote('');
      setMessaggio('Account del Neighbor disattivato con successo.');
    } catch (errore) {
      setMessaggio(messaggioErrore(errore, 'disattivare l’account del Neighbor'));
      setErroreAzione(true);
    } finally {
      setAzioneInCorso(false);
    }
  }

  const filtroAttivo = filtro.trim();
  const titoloTabella = filtroAttivo
    ? `Risultati della ricerca per "${filtroAttivo}"`
    : `Neighbor verificati (${neighbors.length})`;

  return (
    <section className="elenco-neighbor-verificati" aria-labelledby="titolo-neighbor-verificati">
      <div className="verificati-intestazione">
        <h2 id="titolo-neighbor-verificati">Neighbors Verificati</h2>
        <button
          className="pulsante-secondario"
          type="button"
          disabled={caricamento || azioneInCorso}
          onClick={caricaNeighbors}
        >
          {caricamento ? 'Aggiornamento elenco…' : 'Aggiorna elenco'}
        </button>
      </div>
      {messaggio && (
        <p
          className={erroreAzione ? 'verificati-messaggio verificati-messaggio-errore' : 'verificati-messaggio'}
          role={erroreAzione ? 'alert' : 'status'}
        >
          {messaggio}
        </p>
      )}
      <div className="verificati-toolbar">
        <label className="verificati-ricerca-label" htmlFor="filtro-neighbor-verificati">
          Cerca per nome o codice Neighbor
        </label>
        <div className="verificati-ricerca-campo">
          <svg
            className="verificati-ricerca-icona"
            viewBox="0 0 20 20"
            fill="none"
            aria-hidden="true"
          >
            <circle cx="8.5" cy="8.5" r="5.5" stroke="currentColor" strokeWidth="1.8" />
            <path d="M12.8 12.8L17 17" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" />
          </svg>
          <input
            id="filtro-neighbor-verificati"
            type="search"
            placeholder="Cerca per nome o codice Neighbor…"
            value={filtro}
            onChange={(evento) => setFiltro(evento.target.value)}
          />
        </div>
      </div>

      {caricamento && <p role="status">Caricamento dell’elenco…</p>}
      {erroreElenco && <p className="verificati-errore" role="alert">{erroreElenco}</p>}
      {!caricamento && !erroreElenco && neighbors.length === 0 && (
        <p className="verificati-stato-vuoto">Non ci sono Neighbor verificati.</p>
      )}

      {!erroreElenco && neighbors.length > 0 && (
        <div className="verificati-layout">
          <TabellaNeighbors
            neighbors={neighborsFiltrati}
            codiceSelezionato={codiceSelezionato}
            azioneInCorso={azioneInCorso}
            ariaLabel="Neighbor verificati"
            intestazioneCard={titoloTabella}
            etichettaStato="Attivo"
            classeStato="stato-attivo"
            classePulsanteSelezione="verificati-selezione"
            etichettaAzione="Disattiva Account"
            classeAzione="pulsante-pericolo-outline"
            messaggioVuoto="Nessun Neighbor corrisponde alla ricerca."
            onSeleziona={selezionaNeighbor}
          />

          <div className="verificati-profilo" aria-live="polite">
            {!codiceSelezionato && (
              <p className="verificati-profilo-placeholder">
                Seleziona un Neighbor per avviare la disattivazione.
              </p>
            )}
            {caricamentoProfilo && <p role="status">Caricamento del profilo…</p>}
            {erroreProfilo && <p className="verificati-errore" role="alert">{erroreProfilo}</p>}
            {profilo && (
              <>
                <h3>{profilo.nome} {profilo.cognome}</h3>
                <p>Codice Neighbor: <strong>{profilo.codiceNeighbor}</strong></p>
                <form className="modulo-disattivazione" onSubmit={confermaDisattivazione}>
                  <label htmlFor="motivo-disattivazione">Motivo disattivazione</label>
                  <select
                    id="motivo-disattivazione"
                    required
                    value={motivoDisattivazione}
                    onChange={(evento) => setMotivoDisattivazione(evento.target.value)}
                  >
                    <option value="">Seleziona un motivo</option>
                    <option value="DIMISSIONI_VOLONTARIE">Dimissioni volontarie</option>
                    <option value="INATTIVITA_PROLUNGATA">Inattività prolungata</option>
                    <option value="VIOLAZIONE_DEL_REGOLAMENTO">Violazione del regolamento</option>
                    <option value="TRASFERIMENTO_ALTRA_COMUNITA">Trasferimento in un'altra comunità</option>
                    <option value="ALTRO">Altro</option>
                  </select>

                  <label htmlFor="note-disattivazione">Note / Dettagli motivazione (facoltative)</label>
                  <textarea
                    id="note-disattivazione"
                    maxLength={255}
                    value={note}
                    onChange={(evento) => setNote(evento.target.value)}
                    aria-describedby="contatore-note-disattivazione"
                  />
                  <p id="contatore-note-disattivazione" className="contatore-note">
                    {note.length}/255 caratteri
                  </p>

                  <div className="verificati-azioni">
                    <button
                      className="pulsante-primario"
                      type="submit"
                      disabled={azioneInCorso || !motivoDisattivazione}
                    >
                      {azioneInCorso ? 'Disattivazione in corso…' : 'Conferma Disattivazione'}
                    </button>
                  </div>
                </form>
              </>
            )}
          </div>
        </div>
      )}
    </section>
  );
}

export default ElencoNeighborVerificati;
