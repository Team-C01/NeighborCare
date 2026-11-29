# Category Partition — UC_B_03 (TC_B_14)

Fonte: [UC_B_03 – Crea Richiesta IA](../rad/uc/UC_B_03.md) (Requisito: `RF_B_14`; Test Plan: `TC_B_14`), Entry Condition, passi 1–6 del flusso principale, scenario alternativo `5.a1`–`5.a3` e scenari di errore `2.e1`, `4.e1`, `4.f1`.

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
| PA1 | Flusso audio = `NULL` o vuoto (`length == 0`) `[if PM_OK] [ERROR]` | `NULL` / `byte[0]` (`0s`) |
| PA2 | Flusso audio != `NULL` e non vuoto (`length > 0`) `[if PM_OK] [PROPERTY PA_OK]` | `audio_richiesta.wav` (`22s`) |

**Categoria DA: Durata Audio**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| DA1 | Durata > 2 minuti (`> 120s`) `[if PA_OK] [ERROR]` | `145s` (`2m 25s`) |
| DA2 | Durata <= 2 minuti (`0s < durata <= 120s`) `[if PA_OK] [PROPERTY DA_OK]` | `22s` |

## Parametro: Servizio IA

**Categoria DS: Disponibilità Servizio IA**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| DS1 | Servizio IA = `NON DISPONIBILE` (errore di rete o API non raggiungibile) `[if DA_OK] [ERROR]` | `NON DISPONIBILE` (`503 Service Unavailable`) |
| DS2 | Servizio IA = `DISPONIBILE` `[if DA_OK] [PROPERTY DS_OK]` | `DISPONIBILE` (`200 OK`) |

## Parametro: Dati Estratti (DatiRichiestaDTO)

**Categoria ED: Esito Elaborazione IA**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| ED1 | Audio incomprensibile / trascrizione fallita `[if DS_OK] [ERROR]` | Rumore di fondo non intelligibile |
| ED2 | Audio trascritto correttamente, ma uno o più campi obbligatori mancanti o non validi `[if DS_OK] [PROPERTY ED_OK]` | Trascrizione valida con `luogoConsegna = NULL` |
| ED3 | Audio trascritto correttamente e tutti i campi obbligatori estratti e validi `[if DS_OK] [PROPERTY ED_OK]` | Tutti i campi estratti e validi (`DatiRichiestaDTO` completo) |

## Parametro: Riepilogo e Conferma

**Categoria AR: Azione su Riepilogo**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| AR1 | Modifica manuale di uno o più campi con valori non validi `[if ED_OK] [ERROR]` | `luogoConsegna = "Via Verdi"` (senza civico e città) |
| AR2 | Modifica manuale di uno o più campi con valori validi e nuova conferma `[if ED_OK] [PROPERTY AR_OK]` | `luogoConsegna = "Via Verdi 5, Salerno"` + conferma |
| AR3 | Conferma dei dati estratti senza modifiche `[if ED_OK] [PROPERTY AR_OK]` | Conferma diretta senza modifiche |

**Vincoli:**
- All'interno di ciascuna categoria le scelte sono mutuamente esclusive (`PM1` vs `PM2`; `PA1` vs `PA2`; `DA1` vs `DA2`; `DS1` vs `DS2`; `ED1` vs `ED2` vs `ED3`; `AR1` vs `AR2` vs `AR3`).
- Le scelte marcate come `[ERROR]` (`PM1`, `PA1`, `DA1`, `DS1`, `ED1`, `AR1`) interrompono immediatamente la valutazione delle categorie successive producendo un singolo frame di errore.
- Le categorie sono valutate in catena tramite le proprietà `[if PM_OK]`, `[if PA_OK]`, `[if DA_OK]`, `[if DS_OK]` ed `[if ED_OK]`.
- Entrambe le scelte `ED2` ed `ED3` attivano la proprietà `[PROPERTY ED_OK]`, generando $2 \times 3 = 6$ combinazioni con la categoria `AR`. In particolare, la combinazione `ED2, AR3` (campi obbligatori mancanti o non validi confermati senza alcuna modifica) produce esito di errore in fase di convalida finale (passo 6 di `UC_B_03`).

I [Test Frame](TF_UC_B_03.md) indicano i risultati attesi per ciascuna combinazione valida.