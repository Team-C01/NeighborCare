# Category Partition — UC_C_02

Fonte: [UC_C_02 – Disattiva Neighbor](../rad/uc/UC_C_02.md) (Requisito: `RF_C_09`; Test Plan: `TC_C_09`).

## Parametro: Neighbor

**Categoria SN: Selezione Neighbor**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| SN1 | Neighbor selezionato = `NULL` `[ERROR]` | `NULL` |
| SN2 | Neighbor selezionato != `NULL` `[PROPERTY SN_OK]` | `NB0012` |

**Categoria ST: Stato Neighbor**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| ST0 | Non applicabile (nessun Neighbor selezionato) `[Alias0]` | `N/A` |
| ST1 | Stato != `VERIFICATO` (es. `DISATTIVATO` o `IN_ATTESA_DI_VERIFICA`) `[ERROR]` | `DISATTIVATO` (`NB0012`) |
| ST2 | Stato = `VERIFICATO` `[if SN_OK]` `[PROPERTY ST_OK]` | `VERIFICATO` (`NB0012`) |

**Categoria CC: Commissioni in Carico**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| CC0 | Non applicabile (Neighbor assente o stato non `VERIFICATO`) `[Alias0]` | `N/A` |
| CC1 | Neighbor impegnato in almeno una richiesta attiva (`ACCETTATA` o `RITIRATA`) `[ERROR]` | `1` |
| CC2 | Nessuna richiesta in carico `[if ST_OK]` | `0` |

## Parametro: Motivo Disattivazione

**Categoria SM: Selezione Motivo**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| SM0 | Non applicabile (Neighbor assente o stato non `VERIFICATO`) `[Alias0]` | `N/A` |
| SM1 | Motivo disattivazione = `NULL` `[ERROR]` | `NULL` |
| SM2 | Motivo valido (scelto tra le voci del menu a tendina) `[if ST_OK]` | `"Dimissioni volontarie"` |

## Parametro: Note/Dettagli Motivazione

**Categoria LN: Lunghezza Note**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| LN0 | Non applicabile (Neighbor assente o stato non `VERIFICATO`) `[Alias0]` | `N/A` |
| LN1 | Lunghezza > 255 `[ERROR]` | `"Il volontario ha comunicato formalmente tramite e-mail alla segreteria della comunità la propria decisione di interrompere definitivamente il servizio di assistenza a causa di un imminente trasferimento lavorativo in un'altra città italiana a partire dal prossimo mese."` (269 caratteri) |
| LN2 | Lunghezza = 0 || `NULL` (campo vuoto / non compilato) `[if ST_OK]` | `NULL` |
| LN3 | Lunghezza >= 1 AND Lunghezza <= 255 `[if ST_OK]` | `"Trasferimento in un'altra città per motivi lavorativi"` (54 caratteri) |

**Vincoli:**
- Le scelte all'interno di ciascuna categoria sono mutuamente esclusive.
- Se si verifica `SN1` (`[ERROR]`), le categorie successive assumono valore non applicabile (`ST0`, `CC0`, `SM0`, `LN0`).
- Se si verifica `ST1` (`[ERROR]`), il form di disattivazione non viene aperto e le categorie successive assumono valore non applicabile (`CC0`, `SM0`, `LN0`).
- Quando il Neighbor è `VERIFICATO` (`ST2` -> `ST_OK`), i campi `CC`, `SM` e `LN` vengono valutati in modo indipendente senza dipendenze a cascata tra loro.

I [Test Frame](TF_UC_C_02.md) indicano i risultati attesi.