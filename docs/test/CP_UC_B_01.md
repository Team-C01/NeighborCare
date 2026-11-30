# Category Partition — UC_B_01

Fonte: [UC_B_01 – CreaRichiestaForm](../rad/uc/UC_B_01.md) (Requisito: `RF_B_02`; Test Plan: `TC_B_02`).

## Parametro: Tipologia Commissione

**Categoria ST: Selezione Tipologia**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| ST1 | Tipologia = `NULL` `[ERROR]` | `NULL` |
| ST2 | Tipologia != `NULL` (scelta tra le voci presenti nella tendina) `[PROPERTY ST_OK]` | `"Ritiro spesa"` |

## Parametro: Descrizione

**Categoria LD: Lunghezza Descrizione**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| LD1 | Lunghezza < 10 `[ERROR]` | `"Spesa"` (5 caratteri) |
| LD2 | Lunghezza > 1025 `[ERROR]` | *Stringa di 1030 caratteri* |
| LD3 | Lunghezza >= 10 AND Lunghezza <= 1025 `[PROPERTY LD_OK]` | `"Ritiro di una spesa già preparata"` (33 caratteri) |

**Categoria FD: Formato Descrizione**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| FD0 | Non applicabile (lunghezza fuori range) `[Alias0]` | `N/A` |
| FD1 | Composta da soli spazi bianchi `[ERROR]` | `"         "` |
| FD2 | Contiene caratteri validi `[if LD_OK]` | `"Ritiro di una spesa già preparata"` |

## Parametro: Luogo di Ritiro

**Categoria FLR: Formato Luogo Ritiro**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| FLR1 | Indirizzo `NULL` o vuoto `[ERROR]` | `NULL` |
| FLR2 | Indirizzo non vuoto `[PROPERTY FLR_OK]` | `"Via Roma 20, Salerno"` |

**Categoria VLR: Validità Luogo Ritiro**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| VLR0 | Non applicabile (indirizzo `NULL` o vuoto) `[Alias0]` | `N/A` |
| VLR1 | Indirizzo incompleto o non riconoscibile `[ERROR]` | `"Via Roma"` |
| VLR2 | Indirizzo valido `[if FLR_OK]` | `"Via Roma 20, Salerno"` |

## Parametro: Luogo di Consegna

**Categoria FLC: Formato Luogo Consegna**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| FLC1 | Indirizzo `NULL` o vuoto `[ERROR]` | `NULL` |
| FLC2 | Indirizzo non vuoto `[PROPERTY FLC_OK]` | `"Via Verdi 15, Salerno"` |

**Categoria VLC: Validità Luogo Consegna**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| VLC0 | Non applicabile (indirizzo `NULL` o vuoto) `[Alias0]` | `N/A` |
| VLC1 | Indirizzo incompleto o non riconoscibile `[ERROR]` | `"Via Verdi"` |
| VLC2 | Indirizzo valido `[if FLC_OK]` | `"Via Verdi 15, Salerno"` |

## Parametro: Data Ritiro

**Categoria FDR: Formato Data Ritiro**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| FDR1 | Campo vuoto o formato diverso da `GG/MM/AAAA` `[ERROR]` | `"2027-05-23"` |
| FDR2 | Formato valido `GG/MM/AAAA` `[PROPERTY FDR_OK]` | `"23/05/2027"` |

**Categoria VDR: Validità Data Ritiro**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| VDR0 | Non applicabile (data mancante o formato errato) `[Alias0]` | `N/A` |
| VDR1 | Data Ritiro < data odierna `[ERROR]` | `"10/10/2025"` |
| VDR2 | Data Ritiro >= data odierna `[if FDR_OK]` | `"23/05/2027"` |

## Parametro: Data Consegna

**Categoria FDC: Formato Data Consegna**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| FDC1 | Campo vuoto o formato diverso da `GG/MM/AAAA` `[ERROR]` | `NULL` |
| FDC2 | Formato valido `GG/MM/AAAA` `[PROPERTY FDC_OK]` | `"23/05/2027"` |

**Categoria VDC: Validità Data Consegna**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| VDC0 | Non applicabile (data mancante o formato errato) `[Alias0]` | `N/A` |
| VDC1 | Data Consegna < data odierna OR Data Consegna < Data Ritiro `[ERROR]` | `"22/05/2027"` (con Data Ritiro `"23/05/2027"`) |
| VDC2 | Data Consegna >= data odierna AND Data Consegna >= Data Ritiro `[if FDC_OK]` | `"23/05/2027"` |

## Parametro: Fascia Oraria Ritiro

**Categoria FR: Selezione Fascia Ritiro**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| FR1 | Fascia oraria ritiro = `NULL` o non presente nel menu tendina `[ERROR]` | `NULL` |
| FR2 | Fascia oraria ritiro valida (scelta dal menu a tendina) `[PROPERTY FR_OK]` | `"10:00 - 11:00"` |

## Parametro: Fascia Oraria Consegna

**Categoria FC: Selezione Fascia Consegna**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| FC1 | Fascia oraria consegna = `NULL` o non presente nel menu tendina `[ERROR]` | `"9:00 - 10:00"` (precedente al ritiro) |
| FC2 | Fascia oraria consegna valida (scelta dal menu a tendina) `[PROPERTY FC_OK]` | `"11:00 - 12:00"` |

**Vincoli:**
- Le scelte all'interno di ciascuna categoria sono mutuamente esclusive.
- Per i parametri composti da due categorie (`Descrizione`, `Luogo di Ritiro`, `Luogo di Consegna`, `Data Ritiro`, `Data Consegna`), la seconda categoria assume valore non applicabile (`Alias0`) quando la prima scelta attiva un `[ERROR]`.
- I parametri del modulo vengono validati indipendentemente; ciascun caso d'errore isola una singola condizione `[ERROR]` mantenendo validi tutti gli altri campi.

I [Test Frame](TF_UC_B_01.md) indicano i risultati attesi.