import { act } from 'react';
import { createRoot } from 'react-dom/client';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import DashboardRuolo from '../../src/components/DashboardRuolo.jsx';
import NuovaRichiesta from '../../src/sottosistemi/gestione_richieste/pages/NuovaRichiesta.jsx';

const richiestaApi = vi.hoisted(() => ({
  creaRichiesta: vi.fn(),
  ottieniRichiesteMie: vi.fn(),
}));

vi.mock('../../src/sottosistemi/gestione_richieste/services/richiestaService.js', () => richiestaApi);

vi.mock('../../src/components/NavigazioneRuolo.jsx', () => ({
  default: () => <nav />,
}));

vi.mock('../../src/sottosistemi/gestione_neighbor/pages/ElencoNeighborInAttesa.jsx', () => ({
  default: () => <div />,
}));

let container;
let root;

beforeEach(() => {
  globalThis.IS_REACT_ACT_ENVIRONMENT = true;
  richiestaApi.ottieniRichiesteMie.mockResolvedValue([]);
  container = document.createElement('div');
  document.body.append(container);
  root = createRoot(container);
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

async function renderForm(props = {}) {
  await act(async () => root.render(<NuovaRichiesta {...props} />));
  return container;
}

async function renderDashboard() {
  await act(async () => root.render(
    <DashboardRuolo
      identita={{ nome: 'Ada', cognome: 'Rossi', ruolo: 'BENEFICIARIO' }}
      onLogout={vi.fn()}
      logoutInCorso={false}
    />,
  ));
  return container;
}

async function apriModuloDashboard() {
  await act(async () => {
    [...container.querySelectorAll('button')]
      .find((pulsante) => pulsante.textContent.trim() === 'Crea nuova Richiesta')
      .click();
  });
}

function cambiaValore(nome, valore) {
  const campo = container.querySelector(`[name="${nome}"]`);
  const prototipo = campo instanceof HTMLSelectElement
    ? HTMLSelectElement.prototype
    : campo instanceof HTMLTextAreaElement
      ? HTMLTextAreaElement.prototype
      : HTMLInputElement.prototype;
  const setter = Object.getOwnPropertyDescriptor(prototipo, 'value').set;
  setter.call(campo, valore);
  campo.dispatchEvent(new Event('input', { bubbles: true }));
  campo.dispatchEvent(new Event('change', { bubbles: true }));
}

async function compilaModulo() {
  await act(async () => {
    cambiaValore('tipologiaCommissione', 'Ritiro spesa');
    cambiaValore('descrizione', 'Ritiro di una spesa già preparata');
    cambiaValore('luogoRitiro', 'Via Roma 20, Salerno');
    cambiaValore('luogoConsegna', 'Via Verdi 15, Salerno');
    cambiaValore('dataRitiro', '2099-05-23');
    cambiaValore('dataConsegna', '2099-05-23');
    cambiaValore('fasciaOrariaRitiro', '10:00 - 11:00');
    cambiaValore('fasciaOrariaConsegna', '11:00 - 12:00');
  });
}

async function inviaModulo() {
  await act(async () => {
    container.querySelector('form').dispatchEvent(
      new Event('submit', { bubbles: true, cancelable: true }),
    );
  });
}

it('espone gli otto campi e il catalogo definito per TC_B_02.15', async () => {
  await renderForm();

  expect(container.querySelectorAll('form [required]')).toHaveLength(8);
  expect(
    [...container.querySelector('#tipologiaCommissione').options].map((opzione) => opzione.value),
  ).toEqual([
    '',
    'Ritiro spesa',
    'Ritiro beni predisposti',
    'Piccola commissione personale',
    'Altro',
  ]);
});

it('TC_B_02.1 blocca la conferma con campi obbligatori mancanti', async () => {
  await renderForm();
  await inviaModulo();

  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    'Compila tutti i campi obbligatori.',
  );
  expect(richiestaApi.creaRichiesta).not.toHaveBeenCalled();
});

it('TC_B_02.15 mostra nella dashboard la conferma accessibile restituita dal servizio', async () => {
  const risultato = {
    codiceRichiesta: 'REQ-23052027-0099',
    stato: 'IN_ATTESA',
    messaggio: 'Richiesta REQ-23052027-0099 creata con successo',
  };
  richiestaApi.creaRichiesta.mockResolvedValue(risultato);
  await renderDashboard();
  await apriModuloDashboard();
  await compilaModulo();
  await inviaModulo();

  expect(richiestaApi.creaRichiesta).toHaveBeenCalledWith({
    tipologiaCommissione: 'Ritiro spesa',
    descrizione: 'Ritiro di una spesa già preparata',
    luogoRitiro: 'Via Roma 20, Salerno',
    luogoConsegna: 'Via Verdi 15, Salerno',
    dataRitiro: '23/05/2099',
    dataConsegna: '23/05/2099',
    fasciaOrariaRitiro: '10:00 - 11:00',
    fasciaOrariaConsegna: '11:00 - 12:00',
  });
  const conferma = container.querySelector('[role="status"]');
  expect(conferma).not.toBeNull();
  expect(conferma.textContent).toBe(risultato.messaggio);
});

it('TC_B_02 annulla il modulo senza effettuare chiamate API', async () => {
  const onAnnulla = vi.fn();
  await renderForm({ onAnnulla });
  await compilaModulo();

  await act(async () => {
    [...container.querySelectorAll('button')]
      .find((pulsante) => pulsante.textContent.trim() === 'Annulla')
      .click();
  });

  expect(onAnnulla).toHaveBeenCalledOnce();
  expect(richiestaApi.creaRichiesta).not.toHaveBeenCalled();
});

it('TC_B_02 mostra un feedback accessibile in caso di errore di rete', async () => {
  richiestaApi.creaRichiesta.mockRejectedValue(new TypeError('network unavailable'));
  await renderDashboard();
  await apriModuloDashboard();
  await compilaModulo();
  await inviaModulo();

  expect(container.querySelector('[role="alert"]')?.textContent).toContain(
    'Errore di rete durante l’invio.',
  );
  expect(container.querySelector('[role="status"]')).toBeNull();
});
