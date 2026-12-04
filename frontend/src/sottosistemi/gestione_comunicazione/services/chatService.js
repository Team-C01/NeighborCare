import { inviaRichiestaApi } from '../../../services/apiClient.js';

function percorsoChat(idRichiesta) {
  return `/richieste/${encodeURIComponent(idRichiesta)}/chat`;
}

export function ottieniChat(idRichiesta) {
  return inviaRichiestaApi(percorsoChat(idRichiesta));
}

export function ottieniMessaggi(idRichiesta) {
  return inviaRichiestaApi(`${percorsoChat(idRichiesta)}/messaggi`);
}

export function inviaMessaggio(idRichiesta, testo) {
  return inviaRichiestaApi(`${percorsoChat(idRichiesta)}/messaggi`, {
    method: 'POST',
    body: { testo },
  });
}
