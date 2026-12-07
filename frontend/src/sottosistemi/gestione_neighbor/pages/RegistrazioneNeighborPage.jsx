import { useState } from 'react';
import SelettoreComunita from '../../../components/SelettoreComunita.jsx';
import {
  dataMassimaNascita,
  validaCampo,
} from '../../../utilities/validazioneRegistrazione.js';

const TIPI_DOCUMENTO = [
  "Carta d'Identità Elettronica",
  "Carta d'Identità Cartacea",
  'Patente di Guida',
];

const FORMATI_CODICE_DOCUMENTO = {
  "Carta d'Identità Elettronica": /^[A-Z]{2}\d{5}[A-Z]{2}$/,
  "Carta d'Identità Cartacea": /^([A-Z]{2}\d{7}|\d{7}[A-Z]{2})$/,
  'Patente di Guida': /^[A-Z]{2}\d{7}[A-Z]$/,
};

const DIMENSIONE_MASSIMA_DOCUMENTO = 5 * 1024 * 1024;

async function filePdfValido(file) {
  if (!file || file.size < 10 || file.size > DIMENSIONE_MASSIMA_DOCUMENTO) {
    return false;
  }
  const [inizio, fine] = await Promise.all([
    file.slice(0, 5).text(),
    file.slice(Math.max(0, file.size - 1024)).text(),
  ]);
  return inizio === '%PDF-' && fine.includes('%%EOF');
}

function RegistrazioneNeighborPage({ onRegistrazione, onLogin, onClearError, errore }) {
  const [dati, setDati] = useState({
    nome: '',
    cognome: '',
    dataNascita: '',
    indirizzo: '',
    email: '',
    password: '',
  });
  const [comunitaSelezionata, setComunitaSelezionata] = useState(null);
  const [tipoDocumento, setTipoDocumento] = useState('');
  const [codiceDocumento, setCodiceDocumento] = useState('');
  const [fileDocumento, setFileDocumento] = useState(null);
  const [erroreFile, setErroreFile] = useState('');
  const [erroreComunita, setErroreComunita] = useState('');
  const [invioInCorso, setInvioInCorso] = useState(false);
  const [erroriCampi, setErroriCampi] = useState({});

  function aggiornaCampo(evento) {
    const { name, value } = evento.target;
    setDati((precedenti) => ({ ...precedenti, [name]: value }));
    onClearError();
    setErroriCampi((precedenti) => ({
      ...precedenti,
      [name]: validaCampo(name, value),
    }));
  }

  async function gestisciInvio(evento) {
    evento.preventDefault();
    const nuoviErrori = Object.fromEntries(
      Object.entries(dati).map(([nomeCampo, valore]) => [
        nomeCampo,
        validaCampo(nomeCampo, valore),
      ]),
    );
    if (Object.values(nuoviErrori).some(Boolean)) {
      setErroriCampi(nuoviErrori);
      return;
    }

    const formatoCodice = FORMATI_CODICE_DOCUMENTO[tipoDocumento];
    if (!formatoCodice) {
      setErroriCampi((precedenti) => ({
        ...precedenti,
        tipoDocumento: 'Seleziona un tipo di documento.',
      }));
      return;
    }
    if (!formatoCodice.test(codiceDocumento)) {
      setErroriCampi((precedenti) => ({
        ...precedenti,
        codiceDocumento: 'Inserisci un codice valido per il tipo di documento selezionato.',
      }));
      return;
    }
    if (!comunitaSelezionata) {
      setErroreComunita('Seleziona una comunità dai risultati della ricerca.');
      return;
    }
    let pdfValido = false;
    try {
      pdfValido = await filePdfValido(fileDocumento);
    } catch {
      setErroreFile('Impossibile leggere il file selezionato. Riprova.');
      return;
    }
    if (!pdfValido) {
      setErroreFile('Seleziona un solo PDF valido di dimensione massima 5 MB.');
      return;
    }

    setInvioInCorso(true);
    try {
      await onRegistrazione({
        ...dati,
        idComunita: comunitaSelezionata.idComunita,
        tipoDocumento,
        codiceDocumento,
        immagineDocumento: fileDocumento,
      });
    } finally {
      setInvioInCorso(false);
    }
  }

  return (
    <main className="pagina-autenticazione">
      <section className="scheda-autenticazione scheda-registrazione" aria-labelledby="titolo-registrazione-neighbor">
        <button className="pulsante-secondario" type="button" onClick={onLogin}>
          Torna ad Accedi
        </button>
        <p className="etichetta">NeighborCare</p>
        <h1 id="titolo-registrazione-neighbor">Registrati come Neighbor</h1>
        <p>Inserisci i tuoi dati e il documento richiesto per la verifica del profilo.</p>
        <form className="modulo-registrazione" noValidate onSubmit={gestisciInvio}>
          {[
            ['nome', 'Nome', 'given-name', 'Es. Mario'],
            ['cognome', 'Cognome', 'family-name', 'Es. Rossi'],
          ].map(([nomeCampo, etichetta, autocomplete, placeholder]) => (
            <label key={nomeCampo}>
              {etichetta}
              <input
                name={nomeCampo}
                autoComplete={autocomplete}
                placeholder={placeholder}
                value={dati[nomeCampo]}
                onChange={aggiornaCampo}
                aria-invalid={Boolean(erroriCampi[nomeCampo])}
              />
              {erroriCampi[nomeCampo] && <span className="messaggio-errore" role="alert">{erroriCampi[nomeCampo]}</span>}
            </label>
          ))}
          <label htmlFor="data-nascita-neighbor">Data di nascita</label>
          <input
            id="data-nascita-neighbor"
            name="dataNascita"
            type="date"
            min="1900-01-01"
            max={dataMassimaNascita()}
            value={dati.dataNascita}
            onChange={aggiornaCampo}
            aria-invalid={Boolean(erroriCampi.dataNascita)}
          />
          {erroriCampi.dataNascita && <p className="messaggio-errore" role="alert">{erroriCampi.dataNascita}</p>}
          {[
            ['indirizzo', 'Indirizzo', 'street-address', 'Es. Via Roma 26, Salerno'],
            ['email', 'Email', 'email', 'nome@dominio.it'],
            ['password', 'Password', 'new-password', 'Inserisci la tua password'],
          ].map(([nomeCampo, etichetta, autocomplete, placeholder]) => (
            <label key={nomeCampo}>
              {etichetta}
              <input
                name={nomeCampo}
                type={nomeCampo === 'password' ? 'password' : nomeCampo === 'email' ? 'email' : 'text'}
                autoComplete={autocomplete}
                placeholder={placeholder}
                value={dati[nomeCampo]}
                onChange={aggiornaCampo}
                aria-invalid={Boolean(erroriCampi[nomeCampo])}
              />
              {erroriCampi[nomeCampo] && <span className="messaggio-errore" role="alert">{erroriCampi[nomeCampo]}</span>}
            </label>
          ))}
          <SelettoreComunita
            comunitaSelezionata={comunitaSelezionata}
            onSeleziona={(selezione) => {
              setComunitaSelezionata(selezione);
              setErroreComunita('');
            }}
            onClearError={() => setErroreComunita('')}
          />
          {erroreComunita && <p className="messaggio-errore" role="alert">{erroreComunita}</p>}
          <label htmlFor="tipo-documento-neighbor">Tipo documento</label>
          <select
            id="tipo-documento-neighbor"
            value={tipoDocumento}
            onChange={(evento) => {
              setTipoDocumento(evento.target.value);
              onClearError();
              setErroriCampi((precedenti) => ({
                ...precedenti,
                tipoDocumento: '',
                codiceDocumento: '',
              }));
            }}
            aria-invalid={Boolean(erroriCampi.tipoDocumento)}
            required
          >
            <option value="">Seleziona un documento</option>
            {TIPI_DOCUMENTO.map((tipo) => <option key={tipo} value={tipo}>{tipo}</option>)}
          </select>
          {erroriCampi.tipoDocumento && <p className="messaggio-errore" role="alert">{erroriCampi.tipoDocumento}</p>}
          <label htmlFor="codice-documento-neighbor">Codice documento</label>
          <input
            id="codice-documento-neighbor"
            value={codiceDocumento}
            onChange={(evento) => {
              setCodiceDocumento(evento.target.value);
              onClearError();
              setErroriCampi((precedenti) => ({ ...precedenti, codiceDocumento: '' }));
            }}
            aria-invalid={Boolean(erroriCampi.codiceDocumento)}
            required
          />
          {erroriCampi.codiceDocumento && <p className="messaggio-errore" role="alert">{erroriCampi.codiceDocumento}</p>}
          <label htmlFor="immagine-documento-neighbor">Immagine documento (PDF, max 5 MB)</label>
          <input
            id="immagine-documento-neighbor"
            type="file"
            accept="application/pdf,.pdf"
            aria-invalid={Boolean(erroreFile)}
            aria-describedby={erroreFile ? 'errore-file-neighbor' : undefined}
            onChange={(evento) => {
              setFileDocumento(evento.target.files?.[0] ?? null);
              setErroreFile('');
              onClearError();
            }}
            required
          />
          {erroreFile && <p id="errore-file-neighbor" className="messaggio-errore" role="alert">{erroreFile}</p>}
          {errore && <p className="messaggio-errore" role="alert">{errore}</p>}
          <button className="pulsante-primario" type="submit" disabled={invioInCorso}>
            {invioInCorso ? 'Registrazione in corso…' : 'Registrati'}
          </button>
        </form>
      </section>
    </main>
  );
}

export default RegistrazioneNeighborPage;
