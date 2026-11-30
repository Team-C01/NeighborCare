# Category Partition — UC_C_01

Fonte: [UC_C_01 – Verifica Nuovo Neighbor](../rad/uc/UC_C_01.md) (RAD v2.0, sez. 3.5.3).

## Categorie e Scelte

**Parametro: Neighbor**

**Categoria SN: Selezione Neighbor**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| SN1 | `Neighbor selezionato = NULL` `[ERROR]` | `NULL` |
| SN2 | `Neighbor selezionato != NULL` `[PROPERTY SN_OK]` | `NB0022` |

**Categoria ST: Stato Neighbor**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| ST1 | `Stato != IN_ATTESA_DI_VERIFICA` `[if SN_OK]` `[ERROR]` | `VERIFICATO` |
| ST2 | `Stato = IN_ATTESA_DI_VERIFICA` `[if SN_OK]` `[PROPERTY ST_OK]` | `IN_ATTESA_DI_VERIFICA` |

**Vincoli e proprietà:**
* Le scelte all'interno di ciascuna categoria sono mutuamente esclusive.
* La categoria `ST` è applicabile solo se è soddisfatta la proprietà `SN_OK`; in caso contrario (`SN1`) assume valore `ST0` (non applicabile).

I [Test Frame](TF_UC_C_01.md) indicano i risultati attesi.
