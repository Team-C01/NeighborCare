import { inviaRichiestaApi } from '../../../services/apiClient.js';

export function creaRichiesta(dati) {
  return inviaRichiestaApi('/richieste', { method: 'POST', body: dati });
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

export function accettaRichiesta(idRichiesta) {
  return inviaRichiestaApi(`/richieste/${encodeURIComponent(idRichiesta)}/accetta`, {
    method: 'POST',
  });
}
