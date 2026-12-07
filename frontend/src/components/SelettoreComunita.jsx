import { useEffect, useState } from 'react';
import { cercaComunita } from '../services/comunitaService.js';

function SelettoreComunita({ comunitaSelezionata, onSeleziona, onClearError }) {
  const [queryComunita, setQueryComunita] = useState('');
  const [comunita, setComunita] = useState([]);
  const [erroreRicerca, setErroreRicerca] = useState('');
  const [ricercaInCorso, setRicercaInCorso] = useState(false);

  useEffect(() => {
    if (!queryComunita.trim()) {
      setComunita([]);
      setErroreRicerca('');
      setRicercaInCorso(false);
      return undefined;
    }

    let attiva = true;
    const timer = window.setTimeout(() => {
      setRicercaInCorso(true);
      cercaComunita(queryComunita)
        .then((risultati) => {
          if (attiva) {
            setComunita(risultati);
            setErroreRicerca('');
          }
        })
        .catch(() => {
          if (attiva) {
            setComunita([]);
            setErroreRicerca('Ricerca delle comunità non riuscita. Riprova.');
          }
        })
        .finally(() => {
          if (attiva) setRicercaInCorso(false);
        });
    }, 250);

    return () => {
      attiva = false;
      window.clearTimeout(timer);
    };
  }, [queryComunita]);

  return (
    <>
      <label htmlFor="ricerca-comunita">Comunità</label>
      <input
        id="ricerca-comunita"
        type="search"
        role="combobox"
        maxLength="100"
        aria-autocomplete="list"
        aria-expanded={comunita.length > 0}
        aria-controls="risultati-comunita"
        autoComplete="off"
        value={comunitaSelezionata
          ? `${comunitaSelezionata.nome} (C.: ${comunitaSelezionata.nomeCoordinatore} ${comunitaSelezionata.cognomeCoordinatore})`
          : queryComunita}
        onChange={(evento) => {
          onSeleziona(null);
          setComunita([]);
          setRicercaInCorso(false);
          setQueryComunita(evento.target.value);
          setErroreRicerca('');
          onClearError();
        }}
        placeholder="Cerca per comunità o Coordinatore"
        required
      />
      {ricercaInCorso && <p role="status">Ricerca comunità in corso…</p>}
      {erroreRicerca && <p className="messaggio-errore" role="alert">{erroreRicerca}</p>}
      {!ricercaInCorso && queryComunita.trim() && comunita.length === 0 && !erroreRicerca && (
        <p role="status">Nessuna comunità trovata.</p>
      )}
      {comunita.length > 0 && (
        <ul className="risultati-comunita" id="risultati-comunita" role="listbox" aria-label="Comunità disponibili">
          {comunita.map((risultato) => (
            <li key={risultato.idComunita}>
              <button
                className="opzione-comunita"
                type="button"
                role="option"
                aria-selected={false}
                onClick={() => {
                  onSeleziona(risultato);
                  setQueryComunita('');
                  setComunita([]);
                  setErroreRicerca('');
                }}
              >
                {risultato.nome} (C.: {risultato.nomeCoordinatore} {risultato.cognomeCoordinatore})
              </button>
            </li>
          ))}
        </ul>
      )}
      {comunitaSelezionata && (
        <p role="status">
          Comunità selezionata: {comunitaSelezionata.nome} (C.: {comunitaSelezionata.nomeCoordinatore} {comunitaSelezionata.cognomeCoordinatore})
        </p>
      )}
    </>
  );
}

export default SelettoreComunita;
