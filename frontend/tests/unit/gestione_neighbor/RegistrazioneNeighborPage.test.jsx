import { act } from 'react';
import { createRoot } from 'react-dom/client';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import '../../utilities/blobText.js';
import RegistrazioneNeighborPage from '../../../src/sottosistemi/gestione_neighbor/pages/RegistrazioneNeighborPage.jsx';
import { cercaComunita } from '../../../src/services/comunitaService.js';

vi.mock('../../../src/services/comunitaService.js', () => ({
  cercaComunita: vi.fn(),
}));

let container;
let root;
let onRegistrazione;

const comunita = [{
  idComunita: 42,
  nome: 'Comunità sintetica',
  nomeCoordinatore: 'Coordinatore',
  cognomeCoordinatore: 'Test',
}];

const datiBase = {
  nome: 'Ada',
  cognome: 'Rossi',
  dataNascita: '1990-01-01',
  indirizzo: 'Via Roma 1, Salerno',
  email: 'neighbor@example.test',
  password: 'Sicura-2026!',
};

function creaPdf(dimensione) {
  const intestazione = '%PDF-1.4\n';
  const oggettoCatalogo = '1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n';
  const oggettoPagine = '2 0 obj\n<< /Type /Pages /Kids [] /Count 0 >>\nendobj\n';
  const oggetti = intestazione + oggettoCatalogo + oggettoPagine;
  const offsetCatalogo = intestazione.length;
  const offsetPagine = offsetCatalogo + oggettoCatalogo.length;

  function creaCoda(offsetXref) {
    return `xref\n0 3\n0000000000 65535 f \n${
      String(offsetCatalogo).padStart(10, '0')
    } 00000 n \n${
      String(offsetPagine).padStart(10, '0')
    } 00000 n \ntrailer\n<< /Size 3 /Root 1 0 R >>\nstartxref\n${offsetXref}\n%%EOF\n`;
  }

  let padding = 0;
  let coda = creaCoda(oggetti.length);
  if (dimensione !== undefined) {
    padding = dimensione - oggetti.length - coda.length;
    for (let tentativo = 0; tentativo < 3; tentativo += 1) {
      coda = creaCoda(oggetti.length + padding);
      const paddingAggiornato = dimensione - oggetti.length - coda.length;
      if (paddingAggiornato === padding) break;
      padding = paddingAggiornato;
    }
  }

  return new File(
    [oggetti, ' '.repeat(padding), coda],
    'documento.pdf',
    { type: 'application/pdf' },
  );
}

function impostaValore(elemento, valore) {
  const prototipo = elemento instanceof HTMLSelectElement
    ? HTMLSelectElement.prototype
    : HTMLInputElement.prototype;
  const setter = Object.getOwnPropertyDescriptor(prototipo, 'value').set;
  setter.call(elemento, valore);
  elemento.dispatchEvent(new Event(
    elemento instanceof HTMLSelectElement ? 'change' : 'input',
    { bubbles: true },
  ));
}

async function renderPagina() {
  globalThis.IS_REACT_ACT_ENVIRONMENT = true;
  container = document.createElement('div');
  document.body.append(container);
  root = createRoot(container);

  await act(async () => {
    root.render(
      <RegistrazioneNeighborPage
        onRegistrazione={onRegistrazione}
        onLogin={vi.fn()}
        onClearError={vi.fn()}
        errore=""
      />,
    );
  });
}

async function compilaDati(dati = datiBase) {
  for (const [nome, valore] of Object.entries(dati)) {
    await act(async () => {
      impostaValore(container.querySelector(`[name="${nome}"]`), valore);
    });
  }
}

async function selezionaComunita() {
  await act(async () => {
    impostaValore(container.querySelector('#ricerca-comunita'), 'Comunità');
  });
  await act(async () => {
    await new Promise((resolve) => window.setTimeout(resolve, 300));
  });

  const opzione = container.querySelector('#risultati-comunita button');
  expect(opzione).not.toBeNull();
  await act(async () => opzione.click());
}

async function impostaDocumento(tipo, codice) {
  await act(async () => {
    impostaValore(
      container.querySelector('#tipo-documento-neighbor'),
      tipo,
    );
    impostaValore(
      container.querySelector('#codice-documento-neighbor'),
      codice,
    );
  });
}

async function impostaFile(fileOrFiles) {
  const input = container.querySelector('#immagine-documento-neighbor');
  const files = Array.isArray(fileOrFiles)
    ? fileOrFiles
    : fileOrFiles
      ? [fileOrFiles]
      : [];
  await act(async () => {
    Object.defineProperty(input, 'files', {
      configurable: true,
      value: files,
    });
    input.dispatchEvent(new Event('change', { bubbles: true }));
  });
}

async function inviaModulo() {
  await act(async () => {
    container.querySelector('form').dispatchEvent(
      new Event('submit', { bubbles: true, cancelable: true }),
    );
  });

  await vi.waitFor(() => {
    if (
      onRegistrazione.mock.calls.length > 0
      || container.querySelector('[aria-invalid="true"]')
    ) {
      return;
    }
    throw new Error('La validazione del modulo non è ancora terminata');
  });
}

function verificaErroreFileAccessibile(campo) {
  expect(campo.getAttribute('aria-invalid')).toBe('true');
  const identificativiMessaggio = campo.getAttribute('aria-describedby');
  expect(identificativiMessaggio).not.toBeNull();
  const testoMessaggio = identificativiMessaggio
    .split(/\s+/)
    .map((identificativo) => document.getElementById(identificativo)?.textContent.trim())
    .filter(Boolean)
    .join(' ');
  expect(testoMessaggio).not.toBe('');
}

function calcolaDataMassimaNascita() {
  const limite = new Date();
  limite.setFullYear(limite.getFullYear() - 18);
  return [
    limite.getFullYear(),
    String(limite.getMonth() + 1).padStart(2, '0'),
    String(limite.getDate()).padStart(2, '0'),
  ].join('-');
}

beforeEach(() => {
  onRegistrazione = vi.fn().mockResolvedValue(undefined);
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

it('legge i byte dei frammenti restituiti da File.slice', async () => {
  const file = new File(['%PDF-1.4\n%%EOF\n'], 'documento.pdf');

  await expect(file.slice(0, 5).text()).resolves.toBe('%PDF-');
  await expect(file.slice(-6).text()).resolves.toBe('%%EOF\n');
});

it.each([
  ["Carta d'Identità Elettronica", 'AB12345CD'],
  ["Carta d'Identità Cartacea", 'AB1234567'],
  ["Carta d'Identità Cartacea", '1234567AB'],
  ['Patente di Guida', 'AB1234567C'],
])('inoltra i dati validi per %s con un PDF di 5 MB', async (tipo, codice) => {
  const documento = creaPdf(5 * 1024 * 1024);
  expect(documento.size).toBe(5 * 1024 * 1024);
  await renderPagina();
  await compilaDati();
  await selezionaComunita();
  await impostaDocumento(tipo, codice);
  await impostaFile(documento);
  await inviaModulo();

  expect(onRegistrazione).toHaveBeenCalledOnce();
  expect(onRegistrazione).toHaveBeenCalledWith(
    expect.objectContaining({
      ...datiBase,
      idComunita: 42,
      tipoDocumento: tipo,
      codiceDocumento: codice,
      immagineDocumento: documento,
    }),
  );
});

it.each([
  ["Carta d'Identità Elettronica", 'AB1234567'],
  ["Carta d'Identità Cartacea", 'AB12345CD'],
  ['Patente di Guida', 'AB1234567'],
])('rifiuta il codice documento non valido per %s', async (tipo, codice) => {
  await renderPagina();
  await compilaDati();
  await selezionaComunita();
  await impostaDocumento(tipo, codice);
  await impostaFile(creaPdf());
  await inviaModulo();

  expect(
    container.querySelector('#codice-documento-neighbor').getAttribute('aria-invalid'),
  ).toBe('true');
  expect(onRegistrazione).not.toHaveBeenCalled();
});

it.each([
  ['file oltre 5 MB', null],
  ['file non PDF', new File(['contenuto'], 'documento.txt', { type: 'text/plain' })],
  ['file assente', null],
])('rifiuta un %s', async (_caso, documento) => {
  const file = _caso === 'file oltre 5 MB'
    ? creaPdf(5 * 1024 * 1024 + 1)
    : documento;
  await renderPagina();
  await compilaDati();
  await selezionaComunita();
  await impostaDocumento('Patente di Guida', 'AB1234567C');
  await impostaFile(file);
  await inviaModulo();

  verificaErroreFileAccessibile(
    container.querySelector('#immagine-documento-neighbor'),
  );
  expect(onRegistrazione).not.toHaveBeenCalled();
});

it('non inoltra i dati quando il Codice Documento è vuoto', async () => {
  await renderPagina();
  await compilaDati();
  await selezionaComunita();
  await impostaDocumento("Carta d'Identità Elettronica", '');
  await impostaFile(creaPdf());
  await inviaModulo();

  expect(
    container.querySelector('#codice-documento-neighbor').getAttribute('aria-invalid'),
  ).toBe('true');
  expect(onRegistrazione).not.toHaveBeenCalled();
});

it('limita il selettore del documento a un solo file PDF', async () => {
  await renderPagina();

  const file = container.querySelector('#immagine-documento-neighbor');
  expect(file.multiple).toBe(false);
  expect(file.required).toBe(true);
  expect(file.labels.length).toBeGreaterThan(0);
  expect(file.accept).toBe('application/pdf,.pdf');
});

it('accetta la data minima di nascita ammessa', async () => {
  const dataNascita = '1900-01-01';
  await renderPagina();
  await compilaDati({ ...datiBase, dataNascita });
  await selezionaComunita();
  await impostaDocumento('Patente di Guida', 'AB1234567C');
  await impostaFile(creaPdf());
  await inviaModulo();

  expect(
    container.querySelector('[name="dataNascita"]').getAttribute('aria-invalid'),
  ).not.toBe('true');
  expect(onRegistrazione).toHaveBeenCalledOnce();
  expect(onRegistrazione).toHaveBeenCalledWith(
    expect.objectContaining({ dataNascita }),
  );
});

it('accetta la data massima che garantisce diciotto anni', async () => {
  const dataNascita = calcolaDataMassimaNascita();
  await renderPagina();
  await compilaDati({ ...datiBase, dataNascita });
  await selezionaComunita();
  await impostaDocumento('Patente di Guida', 'AB1234567C');
  await impostaFile(creaPdf());
  await inviaModulo();

  expect(
    container.querySelector('[name="dataNascita"]').getAttribute('aria-invalid'),
  ).not.toBe('true');
  expect(onRegistrazione).toHaveBeenCalledOnce();
  expect(onRegistrazione).toHaveBeenCalledWith(
    expect.objectContaining({ dataNascita }),
  );
});

it('rifiuta una data di nascita precedente al minimo ammesso', async () => {
  await renderPagina();
  await compilaDati({ ...datiBase, dataNascita: '1899-12-31' });
  await selezionaComunita();
  await impostaDocumento('Patente di Guida', 'AB1234567C');
  await impostaFile(creaPdf());
  await inviaModulo();

  expect(
    container.querySelector('[name="dataNascita"]').getAttribute('aria-invalid'),
  ).toBe('true');
  expect(onRegistrazione).not.toHaveBeenCalled();
});

it('rifiuta una data che non garantisce ancora diciotto anni', async () => {
  const giornoSuccessivo = new Date(`${calcolaDataMassimaNascita()}T00:00:00`);
  giornoSuccessivo.setDate(giornoSuccessivo.getDate() + 1);
  const dataNascita = [
    giornoSuccessivo.getFullYear(),
    String(giornoSuccessivo.getMonth() + 1).padStart(2, '0'),
    String(giornoSuccessivo.getDate()).padStart(2, '0'),
  ].join('-');
  await renderPagina();
  await compilaDati({ ...datiBase, dataNascita });
  await selezionaComunita();
  await impostaDocumento('Patente di Guida', 'AB1234567C');
  await impostaFile(creaPdf());
  await inviaModulo();

  expect(
    container.querySelector('[name="dataNascita"]').getAttribute('aria-invalid'),
  ).toBe('true');
  expect(onRegistrazione).not.toHaveBeenCalled();
});

it('espone i limiti della data di nascita nel controllo', async () => {
  await renderPagina();

  expect(container.querySelector('[name="dataNascita"]').max).toBe(
    calcolaDataMassimaNascita(),
  );
  expect(container.querySelector('[name="dataNascita"]').min).toBe('1900-01-01');
});
