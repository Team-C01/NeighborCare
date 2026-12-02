import { inviaRichiestaApi } from '../../../services/apiClient.js';

export function creaRichiesta(dati) {
  return inviaRichiestaApi('/richieste', { method: 'POST', body: dati });
}

export function ottieniRichiesteMie() {
  return inviaRichiestaApi('/richieste/mie');
}
