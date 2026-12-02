import { act } from 'react';
import { createRoot } from 'react-dom/client';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import ElencoNeighborInAttesa from '../../../src/sottosistemi/gestione_neighbor/pages/ElencoNeighborInAttesa.jsx';
import {
  attivaNeighbor,
  ottieniNeighborsInAttesa,
  ottieniProfiloNeighbor,
  rifiutaNeighbor,
} from '../../../src/sottosistemi/gestione_neighbor/services/neighborService.js';

vi.mock('../../../src/sottosistemi/gestione_neighbor/services/neighborService.js', () => ({
  attivaNeighbor: vi.fn(),
  ottieniNeighborsInAttesa: vi.fn(),
  ottieniProfiloNeighbor: vi.fn(),
  rifiutaNeighbor: vi.fn(),
}));

const neighbor = {
  codiceNeighbor: 'NB0012',
  nome: 'Ada',
  cognome: 'Rossi',
};

const profilo = {
  ...neighbor,
  dataNascita: '1990-01-02',
  indirizzo: 'Via di prova 1',
  email: 'ada.rossi@example.test',
  tipoDocumento: 'Carta di identità',
  codiceDocumento: 'DOC-SINTETICO-12',
};

let container;
let root;

beforeEach(() => {
  globalThis.IS_REACT_ACT_ENVIRONMENT = true;
  container = document.createElement('div');
  document.body.append(container);
  root = createRoot(container);
  vi.mocked(ottieniNeighborsInAttesa).mockResolvedValue([neighbor]);
  vi.mocked(ottieniProfiloNeighbor).mockResolvedValue(profilo);
  vi.mocked(attivaNeighbor).mockResolvedValue(undefined);
  vi.mocked(rifiutaNeighbor).mockResolvedValue(undefined);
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

async function renderElenco() {
  await act(async () => root.render(<ElencoNeighborInAttesa />));
}

async function clicca(testo) {
  const pulsante = [...container.querySelectorAll('button')].find(
    (elemento) => elemento.textContent.trim() === testo,
  );
  expect(pulsante).toBeDefined();
  await act(async () => pulsante.click());
}

it('TC_C_02.1 non avvia la verifica se nessun profilo è selezionato', async () => {
  await renderElenco();

  expect(container.textContent).toContain(
    'Seleziona un Neighbor per visualizzarne il profilo.',
  );
  expect(container.textContent).not.toContain('Verifica Neighbor');
  expect(attivaNeighbor).not.toHaveBeenCalled();
  expect(rifiutaNeighbor).not.toHaveBeenCalled();
});

it('TC_C_02.2 mostra l’errore e conserva il candidato se non è più in attesa', async () => {
  vi.mocked(attivaNeighbor).mockRejectedValue(
    Object.assign(new Error('stato non valido'), { status: 409 }),
  );
  await renderElenco();
  await clicca('Ada Rossi');
  await clicca('Verifica Neighbor');
  await clicca('Conferma verifica');

  expect(attivaNeighbor).toHaveBeenCalledWith('NB0012');
  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    'Il Neighbor non è più in attesa.',
  );
  expect(container.textContent).toContain('Ada Rossi');
  expect(container.textContent).not.toContain('Verifica confermata.');
});

it('TC_C_02.3 verifica il candidato, lo rimuove e mostra conferma', async () => {
  await renderElenco();
  await clicca('Ada Rossi');
  await clicca('Verifica Neighbor');
  await clicca('Conferma verifica');

  expect(attivaNeighbor).toHaveBeenCalledWith('NB0012');
  expect(container.textContent).not.toContain('Ada Rossi');
  expect(container.querySelector('[role="status"]')?.textContent).toContain(
    'Verifica confermata.',
  );
});

it('rifiuta il candidato senza richiedere una motivazione e lo rimuove dopo il successo', async () => {
  await renderElenco();
  await clicca('Ada Rossi');
  await clicca('Rifiuta Neighbor');

  expect(container.textContent).toContain(
    'Confermi il rifiuto della registrazione di questo Neighbor?',
  );
  expect(container.querySelector('textarea')).toBeNull();
  await clicca('Conferma rifiuto');

  expect(rifiutaNeighbor).toHaveBeenCalledWith('NB0012');
  expect(container.textContent).not.toContain('Ada Rossi');
  expect(container.querySelector('[role="status"]')?.textContent).toContain(
    'Rifiuto registrato.',
  );
});

it('mostra un errore se il caricamento dei dettagli fallisce', async () => {
  vi.mocked(ottieniProfiloNeighbor).mockRejectedValueOnce(
    new Error('dettagli non disponibili'),
  );
  await renderElenco();
  await clicca('Ada Rossi');

  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    'Impossibile caricare i dettagli.',
  );
  expect(attivaNeighbor).not.toHaveBeenCalled();
  expect(rifiutaNeighbor).not.toHaveBeenCalled();
});

it('conserva il candidato e segnala il fallimento dell’aggiornamento', async () => {
  vi.mocked(attivaNeighbor).mockRejectedValueOnce(
    new Error('aggiornamento non riuscito'),
  );
  await renderElenco();
  await clicca('Ada Rossi');
  await clicca('Verifica Neighbor');
  await clicca('Conferma verifica');

  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    'Impossibile aggiornare lo stato del Neighbor.',
  );
  expect(container.textContent).toContain('Ada Rossi');
  expect(container.textContent).not.toContain('Verifica confermata.');
});
