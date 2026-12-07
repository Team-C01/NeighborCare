import { inviaRichiestaApi } from '../../../services/apiClient.js';

const PERCORSO = '/coordinatore/neighbors';

export function registraNeighbor(dati) {
  const body = new FormData();
  for (const [nome, valore] of Object.entries(dati)) {
    body.append(nome, valore);
  }
  return inviaRichiestaApi('/auth/registrazione', {
    method: 'POST',
    body,
  });
}

export function ottieniNeighborsInAttesa() {
  return inviaRichiestaApi(`${PERCORSO}/in-attesa`);
}

export function ottieniNeighborsVerificati() {
  return inviaRichiestaApi(`${PERCORSO}/verificati`);
}

export function ottieniProfiloNeighborVerificato(codiceNeighbor) {
  return inviaRichiestaApi(
    `${PERCORSO}/verificati/${encodeURIComponent(codiceNeighbor)}`,
  );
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

export function disattivaNeighbor(codiceNeighbor, { motivoDisattivazione, note }) {
  return inviaRichiestaApi(
    `${PERCORSO}/${encodeURIComponent(codiceNeighbor)}/disattivazione`,
    {
      method: 'POST',
      body: { motivoDisattivazione, note: note || null },
    },
  );
}
