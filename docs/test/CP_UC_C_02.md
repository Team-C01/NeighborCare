# Category Partition — UC_C_02

Fonte: [UC_C_02 – Disattiva Neighbor](../rad/uc/UC_C_02.md) (RAD v2.0, sez. 3.5.3).

## Categorie e Scelte

**Parametro: Neighbor**

**Categoria SN: Selezione Neighbor**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| SN1 | `Neighbor selezionato = NULL` `[ERROR]` | `NULL` |
| SN2 | `Neighbor selezionato != NULL` `[PROPERTY SN_OK]` | `NB0012` |

**Categoria ST: Stato Neighbor**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| ST1 | `Stato != VERIFICATO` (es. `DISATTIVATO` o `IN_ATTESA_DI_VERIFICA`) `[if SN_OK]` `[ERROR]` | `DISATTIVATO` |
| ST2 | `Stato = VERIFICATO` `[if SN_OK]` `[PROPERTY ST_OK]` | `VERIFICATO` |

**Categoria CC: Commissioni in Carico**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| CC1 | Neighbor impegnato nel completamento di almeno una richiesta presa in carico (`ACCETTATA` o `RITIRATA`) `[if ST_OK]` `[ERROR]` | `1` |
| CC2 | Nessuna richiesta presa in carico `[if ST_OK]` `[PROPERTY CC_OK]` | `0` |

**Parametro: Motivo Disattivazione**

**Categoria SM: Selezione Motivo**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| SM1 | `Motivo disattivazione = NULL` `[if ST_OK]` `[ERROR]` | `NULL` |
| SM2 | Motivo valido (scelto tra le voci nel menù a tendina) `[if ST_OK]` `[PROPERTY SM_OK]` | `Dimissioni volontarie / Trasferimento` |

**Parametro: Note/Dettagli Motivazione**

**Categoria LN: Lunghezza Note**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| LN1 | `Lunghezza > 255` `[if ST_OK]` `[ERROR]` | Stringa > 255 caratteri |
| LN2 | `Lunghezza = 0 \|\| NULL` (campo opzionale non compilato) `[if ST_OK]` `[PROPERTY LN_OK]` | `NULL` |
| LN3 | `Lunghezza >= 1 AND Lunghezza <= 255` `[if ST_OK]` `[PROPERTY LN_OK]` | `"Trasferimento in un'altra città per motivi lavorativi"` |

**Vincoli e proprietà:**
* Le scelte all'interno di ciascuna categoria sono mutuamente esclusive.
* `ST` è applicabile solo se `SN_OK` (altrimenti `ST0`).
* `CC`, `SM` e `LN` sono applicabili solo se `ST_OK` (altrimenti `CC0, SM0, LN0`).

I [Test Frame](TF_UC_C_02.md) indicano i risultati attesi.
