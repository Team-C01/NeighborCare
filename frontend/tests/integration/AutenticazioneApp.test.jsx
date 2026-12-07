import { act } from 'react';
import { createRoot } from 'react-dom/client';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import '../utilities/blobText.js';
import App from '../../src/App.jsx';

const autenticazione = vi.hoisted(() => ({
  ottieniIdentitaCorrente: vi.fn(),
  effettuaLogin: vi.fn(),
  effettuaLogout: vi.fn(),
}));
const registrazione = vi.hoisted(() => ({
  registraBeneficiario: vi.fn(),
}));
const neighborService = vi.hoisted(() => ({
  registraNeighbor: vi.fn(),
  ottieniNeighborsInAttesa: vi.fn(),
  ottieniNeighborsVerificati: vi.fn(),
}));
const comunitaService = vi.hoisted(() => ({
  cercaComunita: vi.fn(),
}));
const richieste = vi.hoisted(() => ({
  accettaRichiesta: vi.fn(),
  creaRichiesta: vi.fn(),
  elaboraRichiestaConIA: vi.fn(),
  ottieniDettagliCompleti: vi.fn(),
  ottieniDettagliParziali: vi.fn(),
  ottieniRichiesteMie: vi.fn(),
  ottieniRichiesteAssegnate: vi.fn(),
  ottieniRichiesteDisponibili: vi.fn(),
}));

vi.mock(
  '../../src/sottosistemi/gestione_utenti/services/autenticazioneService.js',
  () => autenticazione,
);
vi.mock(
  '../../src/sottosistemi/gestione_utenti/services/registrazioneService.js',
  () => registrazione,
);
vi.mock(
  '../../src/sottosistemi/gestione_neighbor/services/neighborService.js',
  () => neighborService,
);
vi.mock('../../src/services/comunitaService.js', () => comunitaService);
vi.mock(
  '../../src/sottosistemi/gestione_richieste/services/richiestaService.js',
  () => richieste,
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

function inserisciSelezione(select, valore) {
  const setter = Object.getOwnPropertyDescriptor(
    HTMLSelectElement.prototype,
    'value',
  ).set;
  setter.call(select, valore);
  select.dispatchEvent(new Event('change', { bubbles: true }));
}

function creaPdfValido() {
  const intestazione = '%PDF-1.4\n';
  const oggettoCatalogo = '1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n';
  const oggettoPagine = '2 0 obj\n<< /Type /Pages /Kids [] /Count 0 >>\nendobj\n';
  const oggetti = intestazione + oggettoCatalogo + oggettoPagine;
  const offsetCatalogo = intestazione.length;
  const offsetPagine = offsetCatalogo + oggettoCatalogo.length;
  const offsetXref = oggetti.length;
  const xref = `xref\n0 3\n0000000000 65535 f \n${
    String(offsetCatalogo).padStart(10, '0')
  } 00000 n \n${
    String(offsetPagine).padStart(10, '0')
  } 00000 n \n`;
  const trailer = `trailer\n<< /Size 3 /Root 1 0 R >>\nstartxref\n${offsetXref}\n%%EOF\n`;
  return new File([oggetti, xref, trailer], 'documento.pdf', {
    type: 'application/pdf',
  });
}

async function apriLogin(app) {
  await clicca(
    [...app.querySelectorAll('button')].find(
      (pulsante) => pulsante.textContent.trim() === 'Accedi',
    ),
  );
}

async function cliccaAzione(app, nome) {
  const azione = [...app.querySelectorAll('button, a')].find((elemento) =>
    nome.test(elemento.textContent.trim()),
  );
  expect(azione).toBeDefined();
  await clicca(azione);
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

async function compilaRegistrazione(app, email = 'nuova@example.test') {
  await act(async () => {
    for (const [nome, valore] of Object.entries({
      nome: 'Ada',
      cognome: 'Rossi',
      dataNascita: '1990-01-01',
      indirizzo: 'Via Roma 1, Salerno',
      email,
      password: 'Sicura-2026!',
    })) {
      inserisciValore(app.querySelector(`[name="${nome}"]`), valore);
    }
    inserisciValore(app.querySelector('#ricerca-comunita'), 'Salerno');
  });
  await act(async () => {
    await new Promise((resolve) => window.setTimeout(resolve, 300));
  });
  const comunita = app.querySelector('#risultati-comunita button');
  expect(comunita).not.toBeNull();
  await clicca(comunita);
}

async function compilaRegistrazioneNeighbor(app) {
  await compilaRegistrazione(app, 'neighbor@example.test');
  await act(async () => {
    inserisciSelezione(
      app.querySelector('#tipo-documento-neighbor'),
      "Carta d'Identità Elettronica",
    );
    inserisciValore(app.querySelector('#codice-documento-neighbor'), 'AB12345CD');
    const file = app.querySelector('#immagine-documento-neighbor');
    Object.defineProperty(file, 'files', {
      configurable: true,
      value: [creaPdfValido()],
    });
    file.dispatchEvent(new Event('change', { bubbles: true }));
  });
}

async function inviaRegistrazione(app) {
  await act(async () => {
    app.querySelector('form').dispatchEvent(
      new Event('submit', { bubbles: true, cancelable: true }),
    );
  });

  await vi.waitFor(() => {
    const beneficiarioChiamato =
      registrazione.registraBeneficiario.mock.calls.length > 0;
    const neighborChiamato =
      neighborService.registraNeighbor.mock.calls.length > 0;
    const modulo = app.querySelector('form');
    const moduloLogin = app.querySelector('form.modulo-login');
    const erroreAccessibile = app.querySelector('[role="alert"]');
    const testoErrore = erroreAccessibile?.textContent.trim();
    const campoInvalido = app.querySelector('[aria-invalid="true"]');
    const beneficiarioCompletato = beneficiarioChiamato
      && app.querySelector('nav[aria-label="Navigazione Beneficiario"]');
    const avvisoNeighbor = app.querySelector(
      'form.modulo-login [role="status"]',
    );
    const neighborCompletato = neighborChiamato
      && app.querySelector('h1#titolo-login')
      && moduloLogin
      && !app.querySelector('form.modulo-registrazione')
      && /registrazione\s+completata/i.test(
        avvisoNeighbor?.textContent ?? '',
      )
      && /in attesa.*verifica/i.test(avvisoNeighbor?.textContent ?? '');
    const erroreServizio = (beneficiarioChiamato || neighborChiamato)
      && modulo
      && testoErrore;
    const erroreValidazione = !beneficiarioChiamato
      && !neighborChiamato
      && campoInvalido;

    if (
      beneficiarioCompletato
      || neighborCompletato
      || erroreServizio
      || erroreValidazione
    ) {
      return;
    }
    throw new Error('La registrazione non ha ancora prodotto un esito osservabile');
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
  comunitaService.cercaComunita.mockResolvedValue([
    {
      idComunita: 1,
      nome: 'Comunità sintetica',
      nomeCoordinatore: 'Ada',
      cognomeCoordinatore: 'Rossi',
    },
  ]);
  registrazione.registraBeneficiario.mockResolvedValue(
    creaIdentita('BENEFICIARIO'),
  );
  neighborService.registraNeighbor.mockResolvedValue(undefined);
  neighborService.ottieniNeighborsInAttesa.mockResolvedValue([]);
  neighborService.ottieniNeighborsVerificati.mockResolvedValue([]);
  richieste.ottieniRichiesteMie.mockResolvedValue([]);
  richieste.ottieniRichiesteAssegnate.mockResolvedValue([]);
  richieste.ottieniRichiesteDisponibili.mockResolvedValue([]);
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
  ['errore generico', new Error('Errore sintetico')],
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

it.each([
  ['errore di rete', new TypeError('Connessione non disponibile')],
  ['errore generico', new Error('Errore sintetico')],
])(
  'mantiene l’accesso anonimo per %s durante il recupero identità',
  async (_caso, errore) => {
    autenticazione.ottieniIdentitaCorrente.mockRejectedValue(errore);

    const app = await renderApp();

    expect(app.querySelector('nav')).toBeNull();
  },
);

it('ignora la risposta del recupero identità dopo lo smontaggio', async () => {
  let completaRecupero;
  autenticazione.ottieniIdentitaCorrente.mockImplementation(
    () => new Promise((resolve) => { completaRecupero = resolve; }),
  );

  const app = await renderApp();
  await act(async () => root.unmount());
  root = undefined;
  await act(async () => completaRecupero(creaIdentita('BENEFICIARIO')));

  expect(app.querySelector('nav')).toBeNull();
});

it('cancella il messaggio di errore del login quando si correggono le credenziali', async () => {
  const identita = creaIdentita('BENEFICIARIO');
  autenticazione.effettuaLogin
    .mockRejectedValueOnce(
      Object.assign(new Error('Credenziali errate'), { status: 401 }),
    )
    .mockResolvedValueOnce(identita);

  const app = await renderApp();
  await apriLogin(app);
  await inviaLogin(app, 'utente@example.test', 'password errata');
  expect(app.querySelector('[role="alert"]')?.textContent).toBe(
    'Email o password non validi.',
  );

  await inviaLogin(app, 'corretta@example.test', 'password corretta');

  expect(autenticazione.effettuaLogin).toHaveBeenNthCalledWith(2, {
    email: 'corretta@example.test',
    password: 'password corretta',
  });
  expect(
    app.querySelector('nav[aria-label="Navigazione Beneficiario"]'),
  ).not.toBeNull();
  expect(app.querySelector('#contenuto-principale')).not.toBeNull();
  expect(
    [...app.querySelectorAll('[role="alert"]')].some(
      (messaggio) =>
        messaggio.textContent.includes('Email o password non validi.'),
    ),
  ).toBe(false);
});

it('completa la registrazione, aggiorna l’identità e chiude la schermata', async () => {
  autenticazione.ottieniIdentitaCorrente.mockRejectedValue(
    Object.assign(new Error('Sessione non autenticata'), { status: 401 }),
  );

  const app = await renderApp();
  await apriLogin(app);
  await cliccaAzione(app, /registr|account/i);
  await compilaRegistrazione(app);
  await inviaRegistrazione(app);

  expect(registrazione.registraBeneficiario).toHaveBeenCalledWith(
    expect.objectContaining({
      nome: 'Ada',
      cognome: 'Rossi',
      email: 'nuova@example.test',
      idComunita: 1,
    }),
  );
  expect(
    app.querySelector('nav[aria-label="Navigazione Beneficiario"]'),
  ).not.toBeNull();
  expect(app.querySelector('form')).toBeNull();
});

it('riporta al login dopo la registrazione Neighbor senza creare una sessione', async () => {
  const app = await renderApp();
  await apriLogin(app);
  await cliccaAzione(app, /registrati come neighbor/i);
  await compilaRegistrazioneNeighbor(app);
  await inviaRegistrazione(app);

  expect(neighborService.registraNeighbor).toHaveBeenCalledOnce();
  expect(app.querySelector('h1#titolo-login')).not.toBeNull();
  expect(app.querySelector('form.modulo-login')).not.toBeNull();
  expect(app.querySelector('form.modulo-registrazione')).toBeNull();
  expect(app.querySelector('nav')).toBeNull();
  expect(app.querySelector('form.modulo-login [role="status"]')?.textContent).toMatch(
    /registrazione\s+completata/i,
  );
  expect(app.querySelector('form.modulo-login [role="status"]')?.textContent).toMatch(
    /in attesa.*verifica/i,
  );
  expect(autenticazione.effettuaLogin).not.toHaveBeenCalled();
  expect(localStorage.length).toBe(0);
  expect(sessionStorage.length).toBe(0);
});

it('mostra un errore accessibile e conserva il form se la registrazione Neighbor fallisce', async () => {
  neighborService.registraNeighbor.mockRejectedValueOnce(
    Object.assign(new Error('Email duplicata'), { status: 409 }),
  );
  const app = await renderApp();
  await apriLogin(app);
  await cliccaAzione(app, /registrati come neighbor/i);
  await compilaRegistrazioneNeighbor(app);
  await inviaRegistrazione(app);

  expect(app.querySelector('form')).not.toBeNull();
  expect(app.querySelector('[role="alert"]')?.textContent.trim()).not.toBe('');
  expect(app.querySelector('nav')).toBeNull();
  expect(autenticazione.effettuaLogin).not.toHaveBeenCalled();
});

it.each([
  ['dati non validi', Object.assign(new Error('Dati non validi'), { status: 400 })],
  ['errore di rete', new TypeError('Connessione non disponibile')],
  ['errore generico', new Error('Errore sintetico')],
])(
  'mostra un errore accessibile se la registrazione Neighbor fallisce per %s',
  async (_caso, errore) => {
    neighborService.registraNeighbor.mockRejectedValueOnce(errore);

    const app = await renderApp();
    await apriLogin(app);
    await cliccaAzione(app, /registrati come neighbor/i);
    await compilaRegistrazioneNeighbor(app);
    await inviaRegistrazione(app);

    expect(neighborService.registraNeighbor).toHaveBeenCalledOnce();
    expect(app.querySelector('form')).not.toBeNull();
    expect(app.querySelector('[role="alert"]')?.textContent.trim()).not.toBe('');
    expect(app.querySelector('nav')).toBeNull();
    expect(autenticazione.effettuaLogin).not.toHaveBeenCalled();
    expect(localStorage.length).toBe(0);
    expect(sessionStorage.length).toBe(0);
  },
);

it.each([
  ['email duplicata', Object.assign(new Error('Duplicata'), { status: 409 })],
  ['dati non validi', Object.assign(new Error('Non valido'), { status: 400 })],
  ['errore di rete', new TypeError('Connessione non disponibile')],
  ['errore generico', new Error('Errore sintetico')],
])(
  'mostra un errore accessibile per %s durante la registrazione',
  async (_caso, errore) => {
    registrazione.registraBeneficiario.mockRejectedValue(errore);
    autenticazione.ottieniIdentitaCorrente.mockRejectedValue(
      Object.assign(new Error('Sessione non autenticata'), { status: 401 }),
    );

    const app = await renderApp();
    await apriLogin(app);
    await cliccaAzione(app, /registr|account/i);
    await compilaRegistrazione(app);
    await inviaRegistrazione(app);

    expect(app.querySelector('[role="alert"]')?.textContent.trim()).not.toBe('');
    expect(app.querySelector('nav')).toBeNull();
  },
);

it('torna al login chiudendo la schermata di registrazione', async () => {
  const app = await renderApp();
  await apriLogin(app);
  await cliccaAzione(app, /registr|account/i);
  await cliccaAzione(app, /accedi|login|indietro/i);

  expect(app.querySelector('label[for="email"]')?.textContent).toBe('Email');
  expect(app.querySelector('label[for="password"]')?.textContent).toBe('Password');
});
