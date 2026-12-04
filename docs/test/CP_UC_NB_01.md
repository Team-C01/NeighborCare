
# Category Partition — UC_NB_01

Fonte: [UC_NB_01 – AccettaRichiesta](../rad/uc/UC_NB_01.md) (Requisito: `RF_NB_06`; Test Plan: `TC_NB_06`).

## Parametro: Neighbor

### Categoria IN: Identificazione Neighbor

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| IN1 | Neighbor = `NULL` `[ERROR]` | `NULL` |
| IN2 | Neighbor != `NULL` `[PROPERTY IN_OK]` | `NB0012` |

### Categoria SN: Stato Neighbor

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| SN0 | Non applicabile (Neighbor non autenticato) `[Alias0]` | `N/A` |
| SN1 | Stato != `VERIFICATO` `[ERROR if IN_OK]` | `IN_ATTESA_DI_VERIFICA` |
| SN2 | Stato = `VERIFICATO` `[if IN_OK]` | `VERIFICATO` |

### Categoria GL: Geolocalizzazione Neighbor

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| GL0 | Non applicabile (Neighbor non autenticato) `[Alias0]` | `N/A` |
| GL1 | Geolocalizzazione = `DISATTIVA` `[ERROR if IN_OK]` | `DISATTIVA` |
| GL2 | Geolocalizzazione = `ATTIVA` `[if IN_OK]` | `ATTIVA` |

## Parametro: Richiesta

### Categoria SR: Selezione Richiesta

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| SR1 | Richiesta selezionata = `NULL` `[ERROR]` | `NULL` |
| SR2 | Richiesta selezionata != `NULL` `[PROPERTY SR_OK]` | `REQ-03062027-0120` |

### Categoria ST: Stato Richiesta

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| ST0 | Non applicabile (nessuna Richiesta selezionata) `[Alias0]` | `N/A` |
| ST1 | Stato != `IN_ATTESA` `[ERROR if SR_OK]` | `ACCETTATA` |
| ST2 | Stato = `IN_ATTESA` `[if SR_OK]` | `IN_ATTESA` |

## Vincoli

- Le scelte all'interno di ciascuna categoria sono mutuamente esclusive.
- Quando si verifica `IN1` (`[ERROR]`), le restanti categorie del parametro Neighbor assumono valore non applicabile (`SN0`, `GL0`).
- Quando si verifica `SR1` (`[ERROR]`), la categoria ST assume valore non applicabile (`ST0`).
- Le scelte `SN1`, `SN2`, `GL1` e `GL2` sono applicabili soltanto quando `IN_OK` è verificato.
- Le scelte `ST1` e `ST2` sono applicabili soltanto quando `SR_OK` è verificato.
- Il percorso valido richiede `IN2`, `SN2`, `GL2`, `SR2` e `ST2`.
- La geolocalizzazione deve essere attiva come precondizione per accedere al flusso di presa in carico.
- Lo stato `IN_ATTESA` costituisce il criterio utilizzato per individuare le richieste da visualizzare nella bacheca.

I [Test Frame](TF_UC_NB_01.md) indicano i risultati attesi.