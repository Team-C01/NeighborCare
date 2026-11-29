# Category Partition — UC_C_01 (TC_C_02)

Fonte: [UC_C_01 – Verifica Nuovo Neighbor](../rad/uc/UC_C_01.md) (Requisito: `RF_C_02`; Test Plan: `TC_C_02`), Entry Condition e passi 1–7 del flusso principale.

## Parametro: Neighbor

**Categoria SN: Selezione Neighbor**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| SN1 | Neighbor selezionato = `NULL` (nessun profilo selezionato) `[ERROR]` | `NULL` |
| SN2 | Neighbor selezionato != `NULL` (profilo candidato selezionato) `[PROPERTY SN_OK]` | `NB0012` |

**Categoria ST: Stato Neighbor**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| ST1 | Stato != `IN_ATTESA_DI_VERIFICA` (es. `VERIFICATO`, `RIFIUTATO`, `DISATTIVATO`) `[if SN_OK] [ERROR]` | `VERIFICATO` (`NB0008`) |
| ST2 | Stato = `IN_ATTESA_DI_VERIFICA` `[if SN_OK] [PROPERTY ST_OK]` | `IN_ATTESA_DI_VERIFICA` (`NB0012`) |

**Vincoli:**
- All'interno di ciascuna categoria le scelte sono mutuamente esclusive (`SN1` vs `SN2`; `ST1` vs `ST2`).
- La scelta `SN1` è marcata come `[ERROR]`: se nessun candidato Neighbor è selezionato, il test termina immediatamente in errore senza valutare la categoria `ST`.
- Le scelte `ST1` e `ST2` dipendono dalla proprietà `[if SN_OK]` e sono quindi valutate solo in combinazione con `SN2`.
- La scelta `ST1` è marcata come `[ERROR]` e produce un frame di errore singolo.

I [Test Frame](TF_UC_C_01.md) indicano i risultati attesi per ciascuna combinazione valida.
