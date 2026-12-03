import { useState } from 'react';
import { creaRichiesta } from '../services/richiestaService.js';

const TIPOLOGIE = [
  'Ritiro spesa',
  'Ritiro beni predisposti',
  'Piccola commissione personale',
  'Altro',
];

const FASCE = [
  '8:00 - 9:00',
  '9:00 - 10:00',
  '10:00 - 11:00',
  '11:00 - 12:00',
  '12:00 - 13:00',
  '13:00 - 14:00',
  '14:00 - 15:00',
  '15:00 - 16:00',
];

const VALORI_INIZIALI = {
  tipologiaCommissione: '',
  descrizione: '',
  luogoRitiro: '',
  luogoConsegna: '',
  dataRitiro: '',
  dataConsegna: '',
  fasciaOrariaRitiro: '',
  fasciaOrariaConsegna: '',
};

function formatoDataApi(dataIso) {
  const corrispondenza = /^(\d{4})-(\d{2})-(\d{2})$/.exec(dataIso);
  if (!corrispondenza) {
    throw new Error('Formato data del modulo non valido');
  }
  const [, anno, mese, giorno] = corrispondenza;
  return `${giorno}/${mese}/${anno}`;
}

function NuovaRichiesta({ onAnnulla, onCreata }) {
  const [dati, setDati] = useState(VALORI_INIZIALI);
  const [errore, setErrore] = useState('');
  const [invioInCorso, setInvioInCorso] = useState(false);

  function aggiornaCampo(evento) {
    const { name, value } = evento.target;
    setDati((precedenti) => ({ ...precedenti, [name]: value }));
  }

  async function gestisciConferma(evento) {
    evento.preventDefault();
    setErrore('');

    const obbligatori = Object.values(dati).every((valore) => String(valore).trim());
    if (!obbligatori) {
      setErrore('Compila tutti i campi obbligatori.');
      return;
    }
    if (dati.descrizione.trim().length < 10 || dati.descrizione.trim().length > 1025) {
      setErrore('La descrizione deve contenere da 10 a 1025 caratteri.');
      return;
    }

    setInvioInCorso(true);
    try {
      const risultato = await creaRichiesta({
        ...dati,
        dataRitiro: formatoDataApi(dati.dataRitiro),
        dataConsegna: formatoDataApi(dati.dataConsegna),
      });
      onCreata(risultato);
    } catch (erroreInvio) {
      if (erroreInvio instanceof TypeError) {
        setErrore('Errore di rete durante l’invio. Controlla la connessione e riprova.');
      } else if (erroreInvio?.status === 400) {
        setErrore('I dati inseriti non sono validi. Controlla il modulo.');
      } else if (erroreInvio?.status === 403) {
        setErrore('Non sei autorizzato a creare richieste.');
      } else {
        setErrore('Non è stato possibile creare la richiesta. Riprova.');
      }
    } finally {
      setInvioInCorso(false);
    }
  }

  return (
    <section className="pannello-richiesta" aria-labelledby="titolo-nuova-richiesta">
      <h1 id="titolo-nuova-richiesta">Nuova Richiesta</h1>
      <form className="modulo-richiesta" onSubmit={gestisciConferma} noValidate>
        <label htmlFor="tipologiaCommissione">Tipologia</label>
        <select id="tipologiaCommissione" name="tipologiaCommissione" value={dati.tipologiaCommissione} onChange={aggiornaCampo} required>
          <option value="">Seleziona una tipologia</option>
          {TIPOLOGIE.map((tipologia) => <option key={tipologia} value={tipologia}>{tipologia}</option>)}
        </select>

        <label htmlFor="descrizione">Descrizione</label>
        <textarea id="descrizione" name="descrizione" value={dati.descrizione} onChange={aggiornaCampo} minLength="10" maxLength="1025" required />

        <label htmlFor="luogoRitiro">Luogo di Ritiro</label>
        <input id="luogoRitiro" name="luogoRitiro" value={dati.luogoRitiro} onChange={aggiornaCampo} maxLength="255" placeholder="Via Roma 20, Salerno" required />

        <label htmlFor="luogoConsegna">Luogo di Consegna</label>
        <input id="luogoConsegna" name="luogoConsegna" value={dati.luogoConsegna} onChange={aggiornaCampo} maxLength="255" placeholder="Via Verdi 15, Salerno" required />

        <label htmlFor="dataRitiro">Data Ritiro</label>
        <input id="dataRitiro" name="dataRitiro" value={dati.dataRitiro} onChange={aggiornaCampo} type="date" required />

        <label htmlFor="dataConsegna">Data Consegna</label>
        <input id="dataConsegna" name="dataConsegna" value={dati.dataConsegna} onChange={aggiornaCampo} type="date" required />

        <label htmlFor="fasciaOrariaRitiro">Fascia oraria ritiro</label>
        <select id="fasciaOrariaRitiro" name="fasciaOrariaRitiro" value={dati.fasciaOrariaRitiro} onChange={aggiornaCampo} required>
          <option value="">Seleziona una fascia</option>
          {FASCE.map((fascia) => <option key={fascia} value={fascia}>{fascia}</option>)}
        </select>

        <label htmlFor="fasciaOrariaConsegna">Fascia oraria consegna</label>
        <select id="fasciaOrariaConsegna" name="fasciaOrariaConsegna" value={dati.fasciaOrariaConsegna} onChange={aggiornaCampo} required>
          <option value="">Seleziona una fascia</option>
          {FASCE.map((fascia) => <option key={fascia} value={fascia}>{fascia}</option>)}
        </select>

        {errore && <p className="messaggio-errore" role="alert">{errore}</p>}
        <div className="azioni-richiesta">
          <button className="pulsante-secondario" type="button" onClick={onAnnulla} disabled={invioInCorso}>Annulla</button>
          <button className="pulsante-primario" type="submit" disabled={invioInCorso}>
            {invioInCorso ? 'Invio in corso…' : 'Conferma richiesta'}
          </button>
        </div>
      </form>
    </section>
  );
}

export default NuovaRichiesta;
