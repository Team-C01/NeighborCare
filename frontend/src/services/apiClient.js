const API_BASE_URL = import.meta.env.VITE_API_URL || '/api';

export class ErroreApi extends Error {
  constructor(status) {
    super(`Richiesta API non riuscita (${status}).`);
    this.name = 'ErroreApi';
    this.status = status;
  }
}

function leggiTokenCsrf() {
  const cookie = document.cookie
    .split('; ')
    .find((elemento) => elemento.startsWith('XSRF-TOKEN='));

  return cookie ? decodeURIComponent(cookie.slice('XSRF-TOKEN='.length)) : null;
}

export async function inviaRichiestaApi(percorso, { method = 'GET', body } = {}) {
  const intestazioni = {};
  const corpoMultipart = typeof FormData !== 'undefined' && body instanceof FormData;

  if (body !== undefined && !corpoMultipart) {
    intestazioni['Content-Type'] = 'application/json';
  }

  if (method !== 'GET' && method !== 'HEAD') {
    const tokenCsrf = leggiTokenCsrf();
    if (!tokenCsrf) {
      throw new Error('Token di sicurezza assente. Ricaricare la sessione e riprovare.');
    }
    intestazioni['X-XSRF-TOKEN'] = tokenCsrf;
  }

  const risposta = await fetch(`${API_BASE_URL}${percorso}`, {
    method,
    credentials: 'same-origin',
    headers: intestazioni,
    ...(body === undefined ? {} : { body: corpoMultipart ? body : JSON.stringify(body) }),
  });

  if (!risposta.ok) {
    throw new ErroreApi(risposta.status);
  }

  if (risposta.status === 204) {
    return undefined;
  }

  return risposta.json();
}
