import { afterEach, expect, it, vi } from 'vitest';
import {
  effettuaLogin,
  effettuaLogout,
  ottieniIdentitaCorrente,
} from '../../src/sottosistemi/gestione_utenti/services/autenticazioneService.js';

afterEach(() => {
  vi.unstubAllGlobals();
  document.cookie = 'XSRF-TOKEN=; Max-Age=0; Path=/';
});

it('recupera l’identità dalla sessione server', async () => {
  const identita = {
    idUtente: 12,
    nome: 'Utente',
    cognome: 'Sintetico',
    email: 'utente@example.test',
    ruolo: 'BENEFICIARIO',
    idComunita: 3,
  };
  const fetchMock = vi.fn().mockResolvedValue({
    ok: true,
    status: 200,
    json: async () => identita,
  });
  vi.stubGlobal('fetch', fetchMock);

  await expect(ottieniIdentitaCorrente()).resolves.toEqual(identita);
  expect(fetchMock).toHaveBeenCalledWith(
    '/api/auth/me',
    expect.objectContaining({ method: 'GET' }),
  );
});

it('invia le credenziali e il token CSRF al login', async () => {
  const identita = {
    idUtente: 12,
    nome: 'Utente',
    cognome: 'Sintetico',
    email: 'utente@example.test',
    ruolo: 'BENEFICIARIO',
    idComunita: 3,
  };
  document.cookie = 'XSRF-TOKEN=token-sintetico; Path=/';
  const fetchMock = vi.fn().mockResolvedValue({
    ok: true,
    status: 200,
    json: async () => identita,
  });
  vi.stubGlobal('fetch', fetchMock);

  await expect(
    effettuaLogin({ email: identita.email, password: 'password sintetica' }),
  ).resolves.toEqual(identita);

  expect(fetchMock).toHaveBeenCalledWith(
    '/api/auth/login',
    expect.objectContaining({
      method: 'POST',
      headers: expect.objectContaining({
        'Content-Type': 'application/json',
        'X-XSRF-TOKEN': 'token-sintetico',
      }),
      body: JSON.stringify({
        email: identita.email,
        password: 'password sintetica',
      }),
    }),
  );
});

it('invia il token CSRF al logout e accetta la risposta senza contenuto', async () => {
  document.cookie = 'XSRF-TOKEN=token-sintetico; Path=/';
  const fetchMock = vi.fn().mockResolvedValue({
    ok: true,
    status: 204,
  });
  vi.stubGlobal('fetch', fetchMock);

  await expect(effettuaLogout()).resolves.toBeUndefined();
  expect(fetchMock).toHaveBeenCalledWith(
    '/api/auth/logout',
    expect.objectContaining({
      method: 'POST',
      headers: expect.objectContaining({
        'X-XSRF-TOKEN': 'token-sintetico',
      }),
    }),
  );
});
