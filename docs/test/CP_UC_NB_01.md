# Category Partition — UC_NB_01 (TC_NB_06)

Fonte: [UC_NB_01 – Presa in Carico Commissioni](../rad/uc/UC_NB_01.md) (Requisito: `RF_NB_06`; Test Plan: `TC_NB_06`), Entry Condition, passi 1–5 del flusso principale e scenari di errore.

## Parametro: Neighbor

**Categoria IN: Identificazione Neighbor**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| IN1 | Neighbor = `NULL` (utente non autenticato / sessione assente o scaduta) `[ERROR]` | `NULL` |
| IN2 | Neighbor != `NULL` (Neighbor autenticato) `[PROPERTY IN_OK]` | `NB0012` |

**Categoria SN: Stato e Comunità Neighbor**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| SN1 | Stato != `VERIFICATO` (es. `IN_ATTESA_DI_VERIFICA`, `DISATTIVATO`, `RIFIUTATO`) oppure Comunità non attiva `[if IN_OK] [ERROR]` | `IN_ATTESA_DI_VERIFICA` (`NB0015`) |
| SN2 | Stato = `VERIFICATO` e Comunità attiva `[if IN_OK] [PROPERTY SN_OK]` | `VERIFICATO` (`NB0012`) |

**Categoria GL: Geolocalizzazione Neighbor**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| GL1 | Geolocalizzazione = `DISATTIVA` `[if SN_OK] [ERROR]` | `DISATTIVA` |
| GL2 | Geolocalizzazione = `ATTIVA` `[if SN_OK] [PROPERTY GL_OK]` | `ATTIVA` |

## Parametro: Richiesta

**Categoria SR: Selezione Richiesta**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| SR1 | Richiesta selezionata = `NULL` o identificativo inesistente nel database `[if GL_OK] [ERROR]` | `NULL` / `REQ9999` |
| SR2 | Richiesta selezionata != `NULL` ed esistente nel database `[if GL_OK] [PROPERTY SR_OK]` | `REQ0042` |

**Categoria AC: Appartenenza Comunità**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| AC1 | Comunità Richiesta != Comunità del Neighbor autenticato `[if SR_OK] [ERROR]` | `COM02` (Neighbor in `COM01`) |
| AC2 | Comunità Richiesta = Comunità del Neighbor autenticato `[if SR_OK] [PROPERTY AC_OK]` | `COM01` (Neighbor in `COM01`) |

**Categoria ST: Stato e Disponibilità Richiesta**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| ST1 | Stato != `IN_ATTESA` (es. `ACCETTATA`, `RITIRATA`, `CONSEGNATA`, `COMPLETATA`, `ANNULLATA`) oppure Richiesta già assegnata ad un altro Neighbor `[if AC_OK] [ERROR]` | `ACCETTATA` (`REQ0039`) |
| ST2 | Stato = `IN_ATTESA` e non assegnata ad alcun Neighbor `[if AC_OK] [PROPERTY ST_OK]` | `IN_ATTESA` (`REQ0042`) |

**Vincoli:**
- All'interno di ciascuna categoria le scelte sono mutuamente esclusive (`IN1` vs `IN2`; `SN1` vs `SN2`; `GL1` vs `GL2`; `SR1` vs `SR2`; `AC1` vs `AC2`; `ST1` vs `ST2`).
- Ogni scelta marcata come `[ERROR]` produce un singolo frame di errore e interrompe la valutazione delle categorie successive.
- Le categorie sono valutate in catena tramite le proprietà `[if IN_OK]`, `[if SN_OK]`, `[if GL_OK]`, `[if SR_OK]` e `[if AC_OK]`.

I [Test Frame](TF_UC_NB_01.md) indicano i risultati attesi per ciascuna combinazione valida.