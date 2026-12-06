import { inviaRichiestaApi } from '../../../services/apiClient.js';

export function cercaComunita(query) {
  return inviaRichiestaApi(`/comunita/ricerca?q=${encodeURIComponent(query)}`);
}

export function registraBeneficiario(dati) {
  return inviaRichiestaApi('/auth/registrazione', {
    method: 'POST',
    body: dati,
  });
}
