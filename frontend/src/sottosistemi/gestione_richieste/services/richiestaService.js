import { inviaRichiestaApi } from '../../../services/apiClient.js';

export function creaRichiesta(dati) {
  return inviaRichiestaApi('/richieste', { method: 'POST', body: dati });
}

export function elaboraRichiestaConIA(audio, durataSecondi) {
  const dati = new FormData();
  dati.append('audio', audio, 'registrazione');
  dati.append('durataSecondi', String(durataSecondi));
  return inviaRichiestaApi('/richieste/ia', { method: 'POST', body: dati });
}

export function ottieniRichiesteMie() {
  return inviaRichiestaApi('/richieste/mie');
}

export function ottieniRichiesteAssegnate() {
  return inviaRichiestaApi('/richieste/assegnate');
}

export function ottieniRichiesteDisponibili() {
  return inviaRichiestaApi('/richieste/comunita');
}

export function ottieniDettagliParziali(idRichiesta) {
  return inviaRichiestaApi(`/richieste/${encodeURIComponent(idRichiesta)}/dettagli`);
}

export function ottieniDettagliCompleti(idRichiesta) {
  return inviaRichiestaApi(`/richieste/${encodeURIComponent(idRichiesta)}/dettagli-completi`);
}

export function accettaRichiesta(idRichiesta) {
  return inviaRichiestaApi(`/richieste/${encodeURIComponent(idRichiesta)}/accetta`, {
    method: 'POST',
  });
}
