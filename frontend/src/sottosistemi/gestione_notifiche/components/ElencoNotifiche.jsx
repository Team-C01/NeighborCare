import { useEffect, useState } from 'react';

import { ottieniNotifiche } from '../services/notificaService';
import './elenco-notifiche.css';

function ElencoNotifiche() {
  const [notifiche, setNotifiche] = useState([]);
  const [inCaricamento, setInCaricamento] = useState(true);
  const [errore, setErrore] = useState('');

  useEffect(() => {
    const controller = new AbortController();

    async function caricaNotifiche() {
      try {
        const risultato = await ottieniNotifiche(controller.signal);
        setNotifiche(risultato);
      } catch {
        if (!controller.signal.aborted) {
          setErrore('Non è stato possibile caricare le notifiche. Riprova più tardi.');
        }
      } finally {
        if (!controller.signal.aborted) {
          setInCaricamento(false);
        }
      }
    }

    void caricaNotifiche();
    return () => controller.abort();
  }, []);

  return (
    <section className="elenco-notifiche" aria-labelledby="titolo-notifiche" aria-busy={inCaricamento}>
      <h2 id="titolo-notifiche">Notifiche</h2>
      {inCaricamento && <p role="status">Caricamento notifiche…</p>}
      {!inCaricamento && errore && <p role="alert">{errore}</p>}
      {!inCaricamento && !errore && notifiche.length === 0 && (
        <p>Non hai notifiche.</p>
      )}
      {!inCaricamento && !errore && notifiche.length > 0 && (
        <ul className="notifiche-lista">
          {notifiche.map((notifica) => (
            <li className="notifica" key={notifica.idNotifica}>
              <article>
                <p className="notifica-tipo">{notifica.tipoNotifica}</p>
                <h3>{notifica.titolo}</h3>
                <p>{notifica.testo}</p>
                <time dateTime={notifica.dataOra}>
                  {new Date(notifica.dataOra).toLocaleString('it-IT')}
                </time>
              </article>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

export default ElencoNotifiche;
