# Category Partition — UC_B_01

> **Creazione di una nuova richiesta tramite form** (`RF_B_02` / `TC_B_02`).

Fonte: [UC_B_01 – Creazione di una nuova richiesta tramite form](../rad/uc/UC_B_01.md), *Test Plan Document* (`C01_TPD_2.docx`, v0.3, sez. 9.2.1) e *Test Case Specification* (`C01_TCS.docx`, v0.1, sez. 2.2.1).

## Parametro: Tipologia Commissione

**Categoria ST: Selezione Tipologia**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| ST1 | Tipologia = `NULL` | `[ERROR]` | `Tipologia commissione = NULL` |
| ST2 | Tipologia != `NULL` (scelta tra le voci presenti nella tendina) | `[PROPERTY ST_OK]` | `Tipologia commissione = Ritiro spesa` |

## Parametro: Descrizione

**Categoria LD: Lunghezza Descrizione**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| LD1 | Lunghezza < 10 | `[if ST_OK]` `[ERROR]` | `Descrizione = "Spesa"` |
| LD2 | Lunghezza > 1025 | `[if ST_OK]` `[ERROR]` | Stringa di 1030 caratteri (> 1025) |
| LD3 | Lunghezza >= 10 AND Lunghezza <= 1025 | `[if ST_OK]` `[PROPERTY LD_OK]` | `"Ritiro di una spesa già preparata"` |

**Categoria FD: Formato Descrizione**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| FD1 | Composta da soli spazi bianchi | `[if LD_OK]` `[ERROR]` | `"              "` |
| FD2 | Contiene caratteri validi | `[if LD_OK]` `[PROPERTY FD_OK]` | `"Ritiro di una spesa già preparata"` |

## Parametro: Luogo di Ritiro

**Categoria FLR: Formato Luogo Ritiro**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| FLR1 | Formato non valido (manca Via, numero civico o città) | `[if FD_OK]` `[ERROR]` | `"Via Roma"` |
| FLR2 | Formato valido (composto da Via, numero civico e città) | `[if FD_OK]` `[PROPERTY FLR_OK]` | `"Via Roma 20, Salerno"` |

**Categoria LLR: Lunghezza Luogo Ritiro**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| LLR1 | Lunghezza < 1 | `[if FLR_OK]` `[ERROR]` | Campo vuoto |
| LLR2 | Lunghezza > 255 | `[if FLR_OK]` `[ERROR]` | Stringa di 260 caratteri nel formato `Via..., N, Città` |
| LLR3 | Lunghezza >= 1 AND Lunghezza <= 255 | `[if FLR_OK]` `[PROPERTY LLR_OK]` *(nel TPD scritto `LR_OK`)* | `"Via Roma 20, Salerno"` |

## Parametro: Luogo di Consegna

**Categoria FLC: Formato Luogo Consegna**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| FLC1 | Formato non valido (manca Via, numero civico o città) | `[if LLR_OK]` `[ERROR]` | `"Via Verdi"` |
| FLC2 | Formato valido (composto da Via, numero civico e città) | `[if LLR_OK]` `[PROPERTY FLC_OK]` | `"Via Verdi 15, Salerno"` |

**Categoria LLC: Lunghezza Luogo Consegna**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| LLC1 | Lunghezza < 1 | `[if FLC_OK]` `[ERROR]` | Campo vuoto |
| LLC2 | Lunghezza > 255 | `[if FLC_OK]` `[ERROR]` | Stringa di 260 caratteri nel formato `Via..., N, Città` |
| LLC3 | Lunghezza >= 1 AND Lunghezza <= 255 | `[if FLC_OK]` `[PROPERTY LLC_OK]` | `"Via Verdi 15, Salerno"` |

## Parametro: Data Ritiro

**Categoria FDR: Formato Data Ritiro**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| FDR1 | Campo vuoto o formato diverso da `GG/MM/AAAA` | `[if LLC_OK]` `[ERROR]` | `2027-05-23` |
| FDR2 | Formato valido `GG/MM/AAAA` | `[if LLC_OK]` `[PROPERTY FDR_OK]` | `23/05/2027` |

**Categoria VDR: Validità Data Ritiro**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| VDR1 | `Data Ritiro < data odierna` | `[if FDR_OK]` `[ERROR]` | `10/10/2025` |
| VDR2 | `Data Ritiro >= data odierna` | `[if FDR_OK]` `[PROPERTY VDR_OK]` | `23/05/2027` |

## Parametro: Data Consegna

**Categoria FDC: Formato Data Consegna**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| FDC1 | Campo vuoto o formato diverso da `GG/MM/AAAA` | `[if VDR_OK]` `[ERROR]` | `NULL` |
| FDC2 | Formato valido `GG/MM/AAAA` | `[if VDR_OK]` `[PROPERTY FDC_OK]` | `23/05/2027` |

**Categoria VDC: Validità Data Consegna**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| VDC1 | `Data Consegna < data odierna` (oppure `< Data Ritiro`) | `[if FDC_OK]` `[ERROR]` | `22/05/2027` (con ritiro `23/05/2027`) |
| VDC2 | `Data Consegna >= data odierna AND Data Consegna >= Data Ritiro` | `[if FDC_OK]` `[PROPERTY VDC_OK]` | `23/05/2027` |

## Parametro: Fascia Oraria Ritiro

**Categoria FR: Selezione Fascia Ritiro**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| FR1 | Fascia oraria ritiro = `NULL` o non presente nella tendina | `[if VDC_OK]` `[ERROR]` | `NULL` |
| FR2 | Fascia oraria ritiro valida (scelta dal menu a tendina) | `[if VDC_OK]` `[PROPERTY FR_OK]` | `10:00 - 11:00` |

## Parametro: Fascia Oraria Consegna

**Categoria FC: Selezione Fascia Consegna**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| FC1 | Fascia oraria consegna = `NULL`, non presente nella tendina o precedente al ritiro | `[if FR_OK]` `[ERROR]` | `09:00 - 10:00` (con ritiro `10:00 - 11:00`) |
| FC2 | Fascia oraria consegna valida (scelta dal menu a tendina e coerente con il ritiro) | `[if FR_OK]` `[PROPERTY FC_OK]` | `11:00 - 12:00` |

**Vincoli:** Le scelte all'interno di ciascuna categoria sono mutuamente esclusive e seguono l'ordine sequenziale di validazione dei campi del form.

I [Test Frame](TF_UC_B_01.md) indicano i risultati attesi.
