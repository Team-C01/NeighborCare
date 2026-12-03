import { inviaRichiestaApi } from '../../../services/apiClient.js';

const PERCORSO = '/coordinatore/neighbors';

export function ottieniNeighborsInAttesa() {
  return inviaRichiestaApi(`${PERCORSO}/in-attesa`);
}

export function ottieniProfiloNeighbor(codiceNeighbor) {
  return inviaRichiestaApi(`${PERCORSO}/${encodeURIComponent(codiceNeighbor)}`);
}

export function attivaNeighbor(codiceNeighbor) {
  return inviaRichiestaApi(
    `${PERCORSO}/${encodeURIComponent(codiceNeighbor)}/verifica`,
    { method: 'POST' },
  );
}

export function rifiutaNeighbor(codiceNeighbor) {
  return inviaRichiestaApi(
    `${PERCORSO}/${encodeURIComponent(codiceNeighbor)}/rifiuta`,
    { method: 'POST' },
  );
}
