import { inviaRichiestaApi } from '../../../services/apiClient.js';
export { cercaComunita } from '../../../services/comunitaService.js';

export function registraBeneficiario(dati) {
  return inviaRichiestaApi('/auth/registrazione', {
    method: 'POST',
    body: dati,
  });
}
