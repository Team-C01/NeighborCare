# Category Partition — UC_C_02

> **Disattivazione dell'account di un Neighbor con motivazione** (`RF_C_09` / `TC_C_09`).

Fonte: [UC_C_02 – Disattivazione dell'account di un Neighbor con motivazione](../rad/uc/UC_C_02.md), *Test Plan Document* (`C01_TPD_2.docx`, v0.3, sez. 9.1.2) e *Test Case Specification* (`C01_TCS.docx`, v0.1, sez. 2.1.2).

## Parametro: Neighbor

**Categoria SN: Selezione Neighbor**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| SN1 | Neighbor selezionato = `NULL` | `[ERROR]` | `ID Neighbor = NULL` |
| SN2 | Neighbor selezionato != `NULL` | `[PROPERTY SN_OK]` | `ID Neighbor = NB0012` |

**Categoria ST: Stato Neighbor**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| ST1 | Stato != `VERIFICATO` (es. `DISATTIVATO` o `IN_ATTESA_DI_VERIFICA`) | `[if SN_OK]` `[ERROR]` | `Stato Neighbor = DISATTIVATO` |
| ST2 | Stato = `VERIFICATO` | `[if SN_OK]` `[PROPERTY ST_OK]` | `Stato Neighbor = VERIFICATO` |

**Categoria CC: Commissioni in Carico**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| CC1 | Neighbor impegnato in almeno una richiesta attiva (`ACCETTATA` o `RITIRATA`) | `[if ST_OK]` `[ERROR]` | `Commissioni in carico = 1` |
| CC2 | Nessuna richiesta in carico | `[if ST_OK]` `[PROPERTY CC_OK]` | `Commissioni in carico = 0` |

## Parametro: Motivo Disattivazione

**Categoria SM: Selezione Motivo**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| SM1 | Motivo disattivazione = `NULL` | `[if CC_OK]` `[ERROR]` | `Motivo disattivazione = NULL` |
| SM2 | Motivo valido (scelto tra le voci del menu a tendina) | `[if CC_OK]` `[PROPERTY SM_OK]` | `Motivo disattivazione = Dimissioni volontarie` |

## Parametro: Note/Dettagli Motivazione

**Categoria LN: Lunghezza Note**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| LN1 | Lunghezza > 255 | `[if SM_OK]` `[ERROR]` | Stringa > 255 caratteri |
| LN2 | Lunghezza = 0 \|\| `NULL` (campo vuoto / non compilato) | `[if SM_OK]` `[PROPERTY LN_OK]` | `Note/ Dettagli Motivazione = NULL` |
| LN3 | Lunghezza >= 1 AND Lunghezza <= 255 | `[if SM_OK]` `[PROPERTY LN_OK]` | `"Trasferimento in un'altra città per motivi lavorativi"` |

**Vincoli:** Le scelte di ciascuna categoria sono mutuamente esclusive e seguono la catena di dipendenze `SN_OK` -> `ST_OK` -> `CC_OK` -> `SM_OK` -> `LN_OK`.

I [Test Frame](TF_UC_C_02.md) indicano i risultati attesi.
