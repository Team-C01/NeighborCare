# Category Partition — UC_B_03

Fonte: [UC_B_03 – Crea Richiesta IA](../rad/uc/UC_B_03.md) (Requisito: `RF_B_14`; Test Plan: `TC_B_14`).

## Parametro: Microfono

**Categoria PM: Permesso Microfono**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| PM1 | Permesso microfono = `NEGATO` `[ERROR]` | `NEGATO` |
| PM2 | Permesso microfono = `CONCESSO` `[PROPERTY PM_OK]` | `CONCESSO` |

## Parametro: Audio

**Categoria PA: Presenza Audio**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| PA0 | Non applicabile (permesso microfono negato) `[Alias0]` | `N/A` |
| PA1 | Flusso audio = `NULL` o vuoto (`length == 0`) `[ERROR]` | `NULL` (`0s`) |
| PA2 | Flusso audio != `NULL` e non vuoto (`length > 0`) `[if PM_OK]` `[PROPERTY PA_OK]` | `"Ho bisogno di ritirare una spesa in Via Roma 12, Salerno..."` |

**Categoria DA: Durata Audio**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| DA0 | Non applicabile (permesso negato o flusso audio vuoto) `[Alias0]` | `N/A` |
| DA1 | Durata > 2 minuti (`120s`) `[ERROR]` | `135s` |
| DA2 | Durata <= 2 minuti (`0 < durata <= 120s`) `[if PA_OK]` `[PROPERTY DA_OK]` | `18s` |

## Parametro: Servizio IA

**Categoria DS: Disponibilità Servizio IA**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| DS0 | Non applicabile (audio non acquisito o fuori durata) `[Alias0]` | `N/A` |
| DS1 | Servizio IA = `NON DISPONIBILE` (errore di rete o API non raggiungibile) `[ERROR]` | `NON DISPONIBILE` |
| DS2 | Servizio di IA = `DISPONIBILE` `[if DA_OK]` `[PROPERTY DS_OK]` | `DISPONIBILE` |

## Parametro: Dati Estratti (DatiRichiestaDTO)

**Categoria ED: Esito Elaborazione IA**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| ED0 | Non applicabile (servizio IA non invocato o non disponibile) `[Alias0]` | `N/A` |
| ED1 | Audio incomprensibile / trascrizione fallita `[ERROR]` | `Trascrizione Fallita` |
| ED2 | Audio trascritto correttamente, ma uno o più campi obbligatori mancanti o non validi `[if DS_OK]` `[PROPERTY ED_OK]` | `Audio trascritto, ma Luogo di consegna = NULL` |
| ED3 | Audio trascritto correttamente e tutti i campi obbligatori estratti e validi `[if DS_OK]` `[PROPERTY ED_OK]` | `Audio trascritto correttamente e tutti i campi validi` |

## Parametro: Riepilogo e Conferma

**Categoria AR: Azione su Riepilogo**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| AR0 | Non applicabile (elaborazione IA non completata) `[Alias0]` | `N/A` |
| AR1 | Modifica manuale di uno o più campi con valori non validi `[ERROR]` | `Luogo di consegna = "Via Verdi"` |
| AR2 | Modifica manuale di uno o più campi con valori validi e nuova conferma `[if ED_OK]` | `Luogo di consegna = "Via Verdi 5, Salerno"` |
| AR3 | Conferma dei dati estratti senza modifiche `[if ED_OK]` | `Nessuna Modifica` |

**Vincoli:**
- Le scelte all'interno di ciascuna categoria sono mutuamente esclusive.
- La pipeline vocale segue una dipendenza sequenziale (`PM` -> `PA` -> `DA` -> `DS` -> `ED` -> `AR`): qualsiasi condizione `[ERROR]` lungo la catena interrompe il flusso e imposta tutte le categorie successive su non applicabile (`Alias0`).
- Quando l'elaborazione IA raggiunge la schermata di riepilogo (`ED2` o `ED3`), le scelte `AR1`, `AR2` e `AR3` sono tutte valutabili; nel caso `ED2 + AR3`, la conferma diretta senza correzioni attiva la validazione finale che blocca il salvataggio.

I [Test Frame](TF_UC_B_03.md) indicano i risultati attesi.