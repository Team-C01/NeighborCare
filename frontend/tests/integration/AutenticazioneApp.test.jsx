import { act } from 'react';
import { createRoot } from 'react-dom/client';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import App from '../../src/App.jsx';

const autenticazione = vi.hoisted(() => ({
  ottieniIdentitaCorrente: vi.fn(),
  effettuaLogin: vi.fn(),
  effettuaLogout: vi.fn(),
}));

vi.mock(
  '../../src/sottosistemi/gestione_utenti/services/autenticazioneService.js',
  () => autenticazione,
);

let container;
let root;

const ruoli = [
  ['BENEFICIARIO', 'Beneficiario', 'Dashboard', '#contenuto-principale'],
  ['NEIGHBOR', 'Neighbor', 'Bacheca richieste', '#bacheca-richieste'],
  ['COORDINATORE', 'Coordinatore', 'Dashboard', '#contenuto-principale'],
];

function creaIdentita(ruolo) {
  return {
    idUtente: 1,
    nome: 'Utente',
    cognome: 'Sintetico',
    email: 'utente@example.test',
    ruolo,
    idComunita: 1,
  };
}

async function renderApp() {
  globalThis.IS_REACT_ACT_ENVIRONMENT = true;
  container = document.createElement('div');
  document.body.append(container);
  root = createRoot(container);

  await act(async () => root.render(<App />));

  return container;
}

async function clicca(elemento) {
  await act(async () => {
    elemento.dispatchEvent(new MouseEvent('click', { bubbles: true }));
  });
}

function inserisciValore(input, valore) {
  const setter = Object.getOwnPropertyDescriptor(
    HTMLInputElement.prototype,
    'value',
  ).set;
  setter.call(input, valore);
  input.dispatchEvent(new Event('input', { bubbles: true }));
}

async function apriLogin(app) {
  await clicca(
    [...app.querySelectorAll('button')].find(
      (pulsante) => pulsante.textContent.trim() === 'Accedi',
    ),
  );
}

async function inviaLogin(app, email, password) {
  inserisciValore(app.querySelector('input[type="email"]'), email);
  inserisciValore(app.querySelector('input[type="password"]'), password);

  await act(async () => {
    app.querySelector('form').dispatchEvent(
      new Event('submit', { bubbles: true, cancelable: true }),
    );
  });
}

afterEach(async () => {
  if (root) {
    await act(async () => root.unmount());
    root = undefined;
  }
  container?.remove();
  container = undefined;
  globalThis.IS_REACT_ACT_ENVIRONMENT = false;
});

beforeEach(() => {
  vi.clearAllMocks();
  localStorage.clear();
  sessionStorage.clear();
  autenticazione.ottieniIdentitaCorrente.mockRejectedValue(
    Object.assign(new Error('Sessione non autenticata'), { status: 401 }),
  );
});

it.each(ruoli)(
  'mostra la dashboard e la sola navigazione disponibile per %s',
  async (ruolo, etichettaRuolo, etichettaNavigazione, destinazione) => {
    autenticazione.ottieniIdentitaCorrente.mockResolvedValue(
      creaIdentita(ruolo),
    );

    const app = await renderApp();
    const navigazione = app.querySelector(
      `nav[aria-label="Navigazione ${etichettaRuolo}"]`,
    );

    expect(navigazione).not.toBeNull();
    expect(navigazione.querySelectorAll('a')).toHaveLength(1);
    const collegamento = navigazione.querySelector('a');
    expect(collegamento?.textContent.trim()).toBe(etichettaNavigazione);
    expect(collegamento?.getAttribute('href')).toBe(destinazione);
    expect(collegamento?.getAttribute('aria-current')).toBe('page');
    expect(app.querySelector(destinazione)).not.toBeNull();
    expect(app.textContent).toContain(etichettaRuolo);
  },
);

it('consente accesso e uscita dalla sessione senza esporre altre pagine', async () => {
  const identita = creaIdentita('BENEFICIARIO');
  autenticazione.effettuaLogin.mockResolvedValue(identita);
  autenticazione.effettuaLogout.mockResolvedValue(undefined);

  const app = await renderApp();
  await apriLogin(app);

  expect(app.querySelector('label[for="email"]')?.textContent).toBe('Email');
  expect(app.querySelector('label[for="password"]')?.textContent).toBe(
    'Password',
  );
  await inviaLogin(app, identita.email, 'password sintetica');

  expect(autenticazione.effettuaLogin).toHaveBeenCalledWith({
    email: identita.email,
    password: 'password sintetica',
  });
  expect(
    app.querySelector('nav[aria-label="Navigazione Beneficiario"]'),
  ).not.toBeNull();
  expect(app.querySelectorAll('nav a')).toHaveLength(1);
  expect(localStorage.length).toBe(0);
  expect(sessionStorage.length).toBe(0);

  await clicca(
    [...app.querySelectorAll('button')].find(
      (pulsante) => pulsante.textContent.trim() === 'Esci',
    ),
  );

  expect(autenticazione.effettuaLogout).toHaveBeenCalledOnce();
  expect(
    app.querySelector('nav[aria-label="Navigazione Beneficiario"]'),
  ).toBeNull();
  expect(app.querySelector('h1')?.textContent).toBe(
    'Il vicinato, un aiuto alla volta.',
  );
});

it('non espone la dashboard a un ruolo non supportato', async () => {
  autenticazione.ottieniIdentitaCorrente.mockResolvedValue(
    creaIdentita('RUOLO_NON_SUPPORTATO'),
  );

  const app = await renderApp();

  expect(app.querySelector('nav')).toBeNull();
  expect(app.querySelector('[role="alert"]')).not.toBeNull();
});

it('mostra un feedback accessibile se le credenziali non sono valide', async () => {
  autenticazione.effettuaLogin.mockRejectedValue(
    Object.assign(new Error('Credenziali non valide'), { status: 401 }),
  );

  const app = await renderApp();
  await apriLogin(app);

  await inviaLogin(app, 'utente@example.test', 'password errata');

  expect(app.querySelector('[role="alert"]')?.textContent).toBe(
    'Email o password non validi.',
  );
  expect(app.querySelector('nav')).toBeNull();
});

it.each([
  [
    'autorizzazione negata',
    Object.assign(new Error('Accesso negato'), { status: 403 }),
  ],
  ['errore di rete', new TypeError('Connessione non disponibile')],
])('mostra un feedback per un %s durante il login', async (_caso, errore) => {
  autenticazione.effettuaLogin.mockRejectedValue(errore);

  const app = await renderApp();
  await apriLogin(app);
  await inviaLogin(app, 'utente@example.test', 'password sintetica');

  expect(app.querySelector('[role="alert"]')?.textContent.trim()).not.toBe('');
  expect(app.querySelector('nav')).toBeNull();
});

it('mostra un feedback accessibile se il logout non riesce', async () => {
  autenticazione.ottieniIdentitaCorrente.mockResolvedValue(
    creaIdentita('BENEFICIARIO'),
  );
  autenticazione.effettuaLogout.mockRejectedValue(
    Object.assign(new Error('Servizio non disponibile'), { status: 503 }),
  );

  const app = await renderApp();
  await clicca(
    [...app.querySelectorAll('button')].find(
      (pulsante) => pulsante.textContent.trim() === 'Esci',
    ),
  );

  expect(app.querySelector('[role="alert"]')?.textContent.trim()).not.toBe('');
});
