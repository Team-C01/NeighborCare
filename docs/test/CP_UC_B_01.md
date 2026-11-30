# Category Partition — UC_B_01

Fonte: [UC_B_01 – CreaRichiestaForm](../rad/uc/UC_B_01.md) (RAD v2.0, sez. 3.5.2).

## Categorie e Scelte

**Parametro: Tipologia Commissione**

**Categoria ST: Selezione Tipologia**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| ST1 | `Tipologia = NULL` `[ERROR]` | `NULL` |
| ST2 | `Tipologia != NULL` (scelta tra le voci presenti nella tendina) `[PROPERTY ST_OK]` | `Ritiro spesa` |

**Parametro: Descrizione**

**Categoria LD: Lunghezza Descrizione**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| LD1 | `Lunghezza < 10` `[ERROR]` | `Spesa` |
| LD2 | `Lunghezza > 1025` `[ERROR]` | Stringa di 1030 caratteri |
| LD3 | `Lunghezza >= 10 AND Lunghezza <= 1025` `[PROPERTY LD_OK]` | `Ritiro di una spesa già preparata` |

**Categoria FD: Formato Descrizione**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| FD1 | Composta da soli spazi bianchi `[if LD_OK]` `[ERROR]` | `"              "` |
| FD2 | Contiene caratteri validi `[if LD_OK]` `[PROPERTY FD_OK]` | `Ritiro di una spesa già preparata` |

**Parametro: Luogo di Ritiro**

**Categoria FLR: Formato Luogo Ritiro**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| FLR1 | Indirizzo `NULL` o vuoto `[ERROR]` | `NULL` |
| FLR2 | Indirizzo non vuoto (1–255 caratteri) `[PROPERTY FLR_OK]` | `Via Roma 20, Salerno` |

**Categoria VLR: Validità Luogo Ritiro**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| VLR1 | Indirizzo incompleto (manca via, numero civico o città) o non riconoscibile `[if FLR_OK]` `[ERROR]` | `Via Roma` |
| VLR2 | Indirizzo valido (composto da via, numero civico e città) `[if FLR_OK]` `[PROPERTY VLR_OK]` | `Via Roma 20, Salerno` |

**Parametro: Luogo di Consegna**

**Categoria FLC: Formato Luogo Consegna**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| FLC1 | Indirizzo `NULL` o vuoto `[ERROR]` | `NULL` |
| FLC2 | Indirizzo non vuoto (1–255 caratteri) `[PROPERTY FLC_OK]` | `Via Verdi 15, Salerno` |

**Categoria VLC: Validità Luogo Consegna**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| VLC1 | Indirizzo incompleto (manca via, numero civico o città) o non riconoscibile `[if FLC_OK]` `[ERROR]` | `Via Verdi` |
| VLC2 | Indirizzo valido (composto da via, numero civico e città) `[if FLC_OK]` `[PROPERTY VLC_OK]` | `Via Verdi 15, Salerno` |

**Parametro: Data Ritiro**

**Categoria FDR: Formato Data Ritiro**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| FDR1 | Campo vuoto o formato diverso da `GG/MM/AAAA` `[ERROR]` | `2027-05-23` |
| FDR2 | Formato valido `GG/MM/AAAA` `[PROPERTY FDR_OK]` | `23/05/2027` |

**Categoria VDR: Validità Data Ritiro**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| VDR1 | `Data Ritiro < data odierna` `[if FDR_OK]` `[ERROR]` | `10/10/2025` |
| VDR2 | `Data Ritiro >= data odierna` `[if FDR_OK]` `[PROPERTY VDR_OK]` | `23/05/2027` |

**Parametro: Data Consegna**

**Categoria FDC: Formato Data Consegna**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| FDC1 | Campo vuoto o formato diverso da `GG/MM/AAAA` `[ERROR]` | `NULL` |
| FDC2 | Formato valido `GG/MM/AAAA` `[PROPERTY FDC_OK]` | `23/05/2027` |

**Categoria VDC: Validità Data Consegna**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| VDC1 | `Data Consegna < data odierna` o `Data Consegna < Data Ritiro` `[if FDC_OK]` `[ERROR]` | `22/05/2027` |
| VDC2 | `Data Consegna >= data odierna AND Data Consegna >= Data Ritiro` `[if FDC_OK]` `[PROPERTY VDC_OK]` | `23/05/2027` |

**Parametro: Fascia Oraria Ritiro**

**Categoria FR: Selezione Fascia Ritiro**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| FR1 | `Fascia oraria ritiro = NULL` o non presente nel menù a tendina `[ERROR]` | `NULL` |
| FR2 | Fascia oraria ritiro valida (scelta dal menù a tendina) `[PROPERTY FR_OK]` | `10:00 - 11:00` |

**Parametro: Fascia Oraria Consegna**

**Categoria FC: Selezione Fascia Consegna**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| FC1 | `Fascia oraria consegna = NULL`, non presente nel menù a tendina o precedente al ritiro `[ERROR]` | `09:00 - 10:00` |
| FC2 | Fascia oraria consegna valida (scelta dal menù a tendina e successiva al ritiro) `[PROPERTY FC_OK]` | `11:00 - 12:00` |

**Vincoli e proprietà:**
* Le scelte all'interno di ciascuna categoria sono mutuamente esclusive.
* `FD` è applicabile solo se `LD_OK` (altrimenti `FD0`); `VLR` solo se `FLR_OK` (altrimenti `VLR0`); `VLC` solo se `FLC_OK` (altrimenti `VLC0`); `VDR` solo se `FDR_OK` (altrimenti `VDR0`); `VDC` solo se `FDC_OK` (altrimenti `VDC0`).

I [Test Frame](TF_UC_B_01.md) indicano i risultati attesi.
