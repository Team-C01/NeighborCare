import { inviaRichiestaApi } from './apiClient.js';

export function cercaComunita(query) {
  return inviaRichiestaApi(`/comunita/ricerca?q=${encodeURIComponent(query)}`);
}
