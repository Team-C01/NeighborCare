import { ErroreApi, inviaRichiestaApi } from '../../../services/apiClient.js';

export async function ottieniIdentitaCorrente() {
  try {
    return await inviaRichiestaApi('/auth/me');
  } catch (errore) {
    if (errore instanceof ErroreApi && errore.status === 401) {
      return null;
    }
    throw errore;
  }
}

export function effettuaLogin(credenziali) {
  return inviaRichiestaApi('/auth/login', {
    method: 'POST',
    body: credenziali,
  });
}

export function effettuaLogout() {
  return inviaRichiestaApi('/auth/logout', { method: 'POST' });
}
