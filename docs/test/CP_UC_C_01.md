# Category Partition — UC_C_01

Fonte: [UC_C_01 – Verifica Nuovo Neighbor](../rad/uc/UC_C_01.md) (Requisito: `RF_C_02`; Test Plan: `TC_C_02`).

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
| ST1 | Stato != `IN_ATTESA_DI_VERIFICA` `[ERROR]` | `VERIFICATO` (`NB0012`) |
| ST2 | Stato = `IN_ATTESA_DI_VERIFICA` `[if SN_OK]` | `IN_ATTESA_DI_VERIFICA` (`NB0012`) |

**Vincoli:**
- Le scelte all'interno di ciascuna categoria sono mutuamente esclusive (`SN1` vs `SN2`; `ST0` vs `ST1` vs `ST2`).
- Quando si verifica `SN1` (`[ERROR]`), la categoria `ST` assume valore non applicabile (`ST0`).
- La scelta `ST2` è valutata in combinazione con `SN2` (`[if SN_OK]`).

I [Test Frame](TF_UC_C_01.md) indicano i risultati attesi.