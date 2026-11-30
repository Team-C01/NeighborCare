# Category Partition — UC_NB_01

Fonte: [UC_NB_01 – AccettaRichiesta](../rad/uc/UC_NB_01.md) (Requisito: `RF_NB_06`; Test Plan: `TC_NB_06`).

## Parametro: Neighbor

**Categoria IN: Identificazione Neighbor**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| IN1 | Neighbor = `NULL` `[ERROR]` | `NULL` |
| IN2 | Neighbor != `NULL` `[PROPERTY IN_OK]` | `NB0012` |

**Categoria SN: Stato Neighbor**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| SN0 | Non applicabile (Neighbor non autenticato) `[Alias0]` | `N/A` |
| SN1 | Stato != `VERIFICATO` `[ERROR]` | `IN_ATTESA_DI_VERIFICA` |
| SN2 | Stato = `VERIFICATO` `[if IN_OK]` | `VERIFICATO` |

**Categoria GL: Geolocalizzazione Neighbor**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| GL0 | Non applicabile (Neighbor non autenticato) `[Alias0]` | `N/A` |
| GL1 | Geolocalizzazione = `DISATTIVA` `[ERROR]` | `DISATTIVA` |
| GL2 | Geolocalizzazione = `ATTIVA` `[if IN_OK]` | `ATTIVA` |

## Parametro: Richiesta

**Categoria CP: Compatibilità Posizione**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| CP1 | Posizione Neighbor non compatibile con la richiesta (`FALSE`) `[ERROR]` | `FALSE` |
| CP2 | Posizione Neighbor compatibile con la richiesta (`TRUE`) `[PROPERTY CP_OK]` | `TRUE` |

**Categoria SR: Selezione Richiesta**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| SR1 | Richiesta selezionata = `NULL` `[ERROR]` | `NULL` |
| SR2 | Richiesta selezionata != `NULL` `[PROPERTY SR_OK]` | `REQ-03062027-0120` |

**Categoria ST: Stato Richiesta**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| ST0 | Non applicabile (nessuna Richiesta selezionata) `[Alias0]` | `N/A` |
| ST1 | Stato != `IN_ATTESA` `[ERROR]` | `ACCETTATA` |
| ST2 | Stato = `IN_ATTESA` `[if SR_OK]` | `IN_ATTESA` |

**Vincoli:**
- Le scelte all'interno di ciascuna categoria sono mutuamente esclusive.
- Quando si verifica `IN1` (`[ERROR]`), le restanti categorie del parametro `Neighbor` assumono valore non applicabile (`SN0`, `GL0`).
- Quando si verifica `SR1` (`[ERROR]`), la categoria `ST` assume valore non applicabile (`ST0`).
- Le scelte valide `SN2` e `GL2` richiedono `IN_OK`, mentre `ST2` richiede `SR_OK`.

I [Test Frame](TF_UC_NB_01.md) indicano i risultati attesi.