import { act } from 'react';
import { createRoot } from 'react-dom/client';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import RegistrazioneBeneficiarioPage from '../../src/sottosistemi/gestione_utenti/pages/RegistrazioneBeneficiarioPage.jsx';
import { cercaComunita } from '../../src/sottosistemi/gestione_utenti/services/registrazioneService.js';

vi.mock(
  '../../src/sottosistemi/gestione_utenti/services/registrazioneService.js',
  () => ({ cercaComunita: vi.fn() }),
);

let container;
let root;
let onRegistrazione;
let onClearError;

const comunita = [{
  idComunita: 42,
  nome: 'Comunità sintetica',
  nomeCoordinatore: 'Coordinatore',
  cognomeCoordinatore: 'Test',
}];

const datiValidi = {
  nome: 'Èlia Maria',
  cognome: 'Della Válle',
  dataNascita: '1990-01-01',
  indirizzo: 'Via Roma 26, Salerno',
  email: 'beneficiaria@example.test',
  password: 'Sicura-2026!',
};

const passwordConCaratteriSpeciali = "Aa1! \"#$%&'()*+,-./:;<=>?@[\\]^_`{|}~";

const emailLunghezzaMassima =
  `${'a'.repeat(64)}@${'b'.repeat(30)}.test`;

const valoriAiLimiti = [
  ['nome minimo', 'nome', 'Al'],
  ['nome massimo', 'nome', 'A'.repeat(50)],
  ['cognome minimo', 'cognome', 'Li'],
  ['cognome massimo', 'cognome', 'L'.repeat(50)],
  ['indirizzo minimo', 'indirizzo', 'Via1'],
  ['indirizzo massimo', 'indirizzo', 'V'.repeat(100)],
  ['indirizzo valido con slash', 'indirizzo', 'Zona San Carlo 41/B, Frosinone'],
  ['email minimo', 'email', 'a@b.co'],
  ['email massimo', 'email', emailLunghezzaMassima],
  ['password minimo', 'password', 'Aa1!xxxx'],
  ['password massimo', 'password', 'Aa1!'.repeat(15)],
  ['password con caratteri speciali ammessi', 'password', passwordConCaratteriSpeciali],
  ['password con spazio ammesso', 'password', 'Aa1! con spazio'],
];

const valoriFuoriLimite = [
  ['nome sotto il minimo', 'nome', 'A'],
  ['nome sopra il massimo', 'nome', 'A'.repeat(51)],
  ['cognome sotto il minimo', 'cognome', 'L'],
  ['cognome sopra il massimo', 'cognome', 'L'.repeat(51)],
  ['indirizzo sotto il minimo', 'indirizzo', 'Via'],
  ['indirizzo sopra il massimo', 'indirizzo', 'V'.repeat(101)],
  ['email sotto il minimo', 'email', 'a@b.c'],
  [
    'email sopra il massimo',
    'email',
    `${'a'.repeat(64)}@${'b'.repeat(31)}.test`,
  ],
  ['password sotto il minimo', 'password', 'Aa1!xxx'],
  ['password di 61 caratteri', 'password', 'Aa1!'.repeat(15) + 'x'],
  ['password di 100 caratteri', 'password', 'Aa1!'.repeat(25)],
];

function impostaValore(elemento, valore) {
  const setter = Object.getOwnPropertyDescriptor(
    HTMLInputElement.prototype,
    'value',
  ).set;
  setter.call(elemento, valore);
  elemento.dispatchEvent(new Event('input', { bubbles: true }));
}

async function renderPagina(errore = '') {
  globalThis.IS_REACT_ACT_ENVIRONMENT = true;
  container = document.createElement('div');
  document.body.append(container);
  root = createRoot(container);

  await act(async () => {
    root.render(
      <RegistrazioneBeneficiarioPage
        onRegistrazione={onRegistrazione}
        onLogin={vi.fn()}
        onClearError={onClearError}
        errore={errore}
      />,
    );
  });
  return container;
}

async function compilaDati(dati = datiValidi) {
  for (const [nome, valore] of Object.entries(dati)) {
    const campo = container.querySelector(`[name="${nome}"]`);
    await act(async () => impostaValore(campo, valore));
  }
}

async function selezionaComunita() {
  const ricerca = container.querySelector('#ricerca-comunita');
  await act(async () => {
    impostaValore(ricerca, 'Comunità');
  });
  await act(async () => {
    await new Promise((resolve) => window.setTimeout(resolve, 300));
  });

  const opzione = container.querySelector('#risultati-comunita button');
  expect(opzione).not.toBeNull();
  await act(async () => {
    opzione.dispatchEvent(new MouseEvent('click', { bubbles: true }));
  });
}

async function inviaModulo() {
  await act(async () => {
    container.querySelector('form').dispatchEvent(
      new Event('submit', { bubbles: true, cancelable: true }),
    );
    await Promise.resolve();
  });
}

beforeEach(() => {
  onRegistrazione = vi.fn().mockResolvedValue(undefined);
  onClearError = vi.fn();
  cercaComunita.mockResolvedValue(comunita);
});

afterEach(async () => {
  if (root) {
    await act(async () => root.unmount());
    root = undefined;
  }
  container?.remove();
  container = undefined;
  globalThis.IS_REACT_ACT_ENVIRONMENT = false;
  vi.clearAllMocks();
});

it('accetta i dati validi con nomi accentati e spazi, indirizzo con spazi e password speciale', async () => {
  await renderPagina();
  await compilaDati();
  await selezionaComunita();
  await inviaModulo();

  expect(onRegistrazione).toHaveBeenCalledOnce();
  expect(onRegistrazione).toHaveBeenCalledWith({
    ...datiValidi,
    idComunita: 42,
  });
});

it('accetta la data limite 1900-01-01 secondo la policy approvata', async () => {
  await renderPagina();
  await compilaDati({ ...datiValidi, dataNascita: '1900-01-01' });
  await selezionaComunita();
  await inviaModulo();

  expect(onRegistrazione).toHaveBeenCalledWith(
    expect.objectContaining({ dataNascita: '1900-01-01' }),
  );
});

it.each(valoriAiLimiti)(
  'accetta %s e inoltra il valore senza alterarlo',
  async (_caso, nomeCampo, valore) => {
    await renderPagina();
    await compilaDati({ ...datiValidi, [nomeCampo]: valore });
    await selezionaComunita();
    await inviaModulo();

    expect(onRegistrazione).toHaveBeenCalledOnce();
    expect(onRegistrazione).toHaveBeenCalledWith(
      expect.objectContaining({ [nomeCampo]: valore, idComunita: 42 }),
    );
  },
);

it.each([
  ['nome', 'Ada7'],
  ['cognome', 'Rossi!'],
  ['indirizzo', 'Via Roma 12 @ Salerno'],
  ['email', 'non-è-una-email'],
  ['password', 'Aa1!abcé'],
  ['dataNascita', '1899-12-31'],
  ['dataNascita', '2010-01-01'],
])('mostra l’errore del campo %s e non inoltra il modulo per input non valido', async (nomeCampo, valore) => {
  await renderPagina();
  await compilaDati({ ...datiValidi, [nomeCampo]: valore });
  await selezionaComunita();
  await inviaModulo();

  const campo = container.querySelector(`[name="${nomeCampo}"]`);
  expect(campo.getAttribute('aria-invalid')).toBe('true');
  const idErrore = campo.getAttribute('aria-describedby');
  expect(idErrore).toBeTruthy();
  expect(container.querySelector(`#${idErrore}`)?.textContent.trim()).not.toBe('');
  expect(onRegistrazione).not.toHaveBeenCalled();
});

it.each(valoriFuoriLimite)(
  'mostra l’errore del campo per %s e non inoltra il modulo',
  async (_caso, nomeCampo, valore) => {
    await renderPagina();
    await compilaDati({ ...datiValidi, [nomeCampo]: valore });
    await selezionaComunita();
    await inviaModulo();

    const campo = container.querySelector(`[name="${nomeCampo}"]`);
    expect(campo.getAttribute('aria-invalid')).toBe('true');
    const idErrore = campo.getAttribute('aria-describedby');
    expect(idErrore).toBeTruthy();
    expect(container.querySelector(`#${idErrore}`)?.textContent.trim()).not.toBe('');
    expect(onRegistrazione).not.toHaveBeenCalled();
  },
);

it('mostra il limite aggiornato per una password di 61 caratteri', async () => {
  await renderPagina();
  await compilaDati({
    ...datiValidi,
    password: 'Aa1!'.repeat(15) + 'x',
  });
  await selezionaComunita();
  await inviaModulo();

  const campo = container.querySelector('[name="password"]');
  const idErrore = campo.getAttribute('aria-describedby');
  expect(container.querySelector(`#${idErrore}`)?.textContent.trim()).toBe(
    'La password deve contenere da 8 a 60 caratteri.',
  );
  expect(onRegistrazione).not.toHaveBeenCalled();
});

it('blocca l’invio quando mancano campi obbligatori e mostra feedback associato', async () => {
  await renderPagina();
  await inviaModulo();

  for (const nomeCampo of ['nome', 'cognome', 'dataNascita', 'indirizzo', 'email', 'password']) {
    const campo = container.querySelector(`[name="${nomeCampo}"]`);
    expect(campo.getAttribute('aria-invalid')).toBe('true');
    const idErrore = campo.getAttribute('aria-describedby');
    expect(idErrore).toBeTruthy();
    expect(container.querySelector(`#${idErrore}`)?.textContent.trim()).not.toBe('');
  }
  expect(onRegistrazione).not.toHaveBeenCalled();
});

it.each([
  'Email già registrata.',
  'Errore temporaneo durante la registrazione.',
])('mostra il messaggio di registrazione ricevuto: %s', async (errore) => {
  await renderPagina(errore);

  expect(container.textContent).toContain(errore);
});

it.each([
  ['dataNascita', 'invalid-date'],
  ['email', 'indirizzo-non-valido'],
])('mostra il feedback specifico per %s non valido', async (nomeCampo, valore) => {
  await renderPagina();
  await compilaDati({ ...datiValidi, [nomeCampo]: valore });
  await inviaModulo();

  const campo = container.querySelector(`[name="${nomeCampo}"]`);
  expect(campo.getAttribute('aria-invalid')).toBe('true');
  const idErrore = campo.getAttribute('aria-describedby');
  expect(container.querySelector(`#${idErrore}`)?.textContent.trim()).not.toBe('');
  expect(onRegistrazione).not.toHaveBeenCalled();
});

it('non invia il modulo valido finché non viene selezionata una comunità', async () => {
  await renderPagina();
  await compilaDati();
  await inviaModulo();

  expect(onRegistrazione).not.toHaveBeenCalled();
  const messaggioErrore = container.querySelector('[role="alert"]');
  expect(messaggioErrore?.textContent).toContain(
    'Seleziona una comunità dai risultati della ricerca.',
  );
});

it('gestisce il fallimento della ricerca delle comunità senza mostrare risultati', async () => {
  cercaComunita.mockRejectedValueOnce(new TypeError('Ricerca non disponibile'));
  await renderPagina();
  await act(async () => {
    impostaValore(
      container.querySelector('#ricerca-comunita'),
      'Comunità',
    );
  });
  await act(async () => {
    await new Promise((resolve) => window.setTimeout(resolve, 300));
  });

  expect(cercaComunita).toHaveBeenCalledOnce();
  expect(container.querySelector('#risultati-comunita button')).toBeNull();
  expect(
    container.querySelector('[role="alert"], [role="status"]')?.textContent.trim(),
  ).not.toBe('');
});

it('ignora la risposta della ricerca quando la pagina è stata smontata', async () => {
  let completaRicerca;
  cercaComunita.mockImplementationOnce(
    () => new Promise((resolve) => { completaRicerca = resolve; }),
  );
  await renderPagina();
  await act(async () => {
    impostaValore(
      container.querySelector('#ricerca-comunita'),
      'Comunità',
    );
  });
  await act(async () => {
    await new Promise((resolve) => window.setTimeout(resolve, 300));
  });
  expect(cercaComunita).toHaveBeenCalledOnce();

  await act(async () => root.unmount());
  root = undefined;
  await act(async () => completaRicerca(comunita));

  expect(container.querySelector('#risultati-comunita button')).toBeNull();
});
