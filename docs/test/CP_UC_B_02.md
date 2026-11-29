# Category Partition — UC_B_02

> **Invio di un messaggio nella chat integrata tra Beneficiario e Neighbor** (`RF_B_15`, `RF_NB_13` / `TC_B_15`).

Fonte: [UC_B_02 – Invio di un messaggio nella chat integrata tra Beneficiario e Neighbor](../rad/uc/UC_B_02.md), *Test Plan Document* (`C01_TPD_2.docx`, v0.3, sez. 9.3.1) e *Test Case Specification* (`C01_TCS.docx`, v0.1, sez. 2.3.1).

## Parametro: Beneficiario

**Categoria IB: Identificazione Beneficiario**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| IB1 | Beneficiario = `NULL` | `[ERROR]` | `ID Beneficiario = NULL` |
| IB2 | Beneficiario != `NULL` | `[PROPERTY IB_OK]` | `ID Beneficiario = BN0005` |

## Parametro: Richiesta

**Categoria TR: Titolarità Richiesta**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| TR1 | Richiesta non creata dal Beneficiario autenticato | `[if IB_OK]` `[ERROR]` | `Titolarità Richiesta = BN0009` (con utente `BN0005`) |
| TR2 | Richiesta creata dal Beneficiario autenticato | `[if IB_OK]` `[PROPERTY TR_OK]` | `Titolarità Richiesta = BN0005` |

**Categoria SR: Selezione Richiesta**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| SR1 | Richiesta selezionata = `NULL` | `[if TR_OK]` `[ERROR]` | `ID Richiesta = NULL` |
| SR2 | Richiesta selezionata != `NULL` | `[if TR_OK]` `[PROPERTY SR_OK]` | `ID Richiesta = REQ-25122027-0150` |

**Categoria PN: Presa in Carico Neighbor**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| PN1 | Nessun Neighbor assegnato alla richiesta | `[if SR_OK]` `[ERROR]` | `ID Neighbor assegnato = NULL` |
| PN2 | Neighbor verificato assegnato alla richiesta | `[if SR_OK]` `[PROPERTY PN_OK]` | `ID Neighbor assegnato = NB0012` |

**Categoria ST: Stato Richiesta**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| ST1 | Stato != `ACCETTATA`, `RITIRATA` o `CONSEGNATA` | `[if PN_OK]` `[ERROR]` | `Stato Richiesta = COMPLETATA` |
| ST2 | Stato = `ACCETTATA`, `RITIRATA` o `CONSEGNATA` | `[if PN_OK]` `[PROPERTY ST_OK]` | `Stato Richiesta = ACCETTATA` |

## Parametro: Messaggio

**Categoria FM: Formato Messaggio**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| FM1 | Messaggio = `NULL`, vuoto (`Lunghezza == 0`) o composto da soli spazi | `[if PN_OK]` *(e `ST_OK`)* `[ERROR]` | `"       "` |
| FM2 | Messaggio != `NULL` e contenente caratteri validi | `[if PN_OK]` *(e `ST_OK`)* `[PROPERTY FM_OK]` | `"Ciao, puoi citofonare al secondo piano quando arrivi? Grazie mille."` |

**Categoria LM: Lunghezza Messaggio**

| ID scelta | Scelta | Vincoli / Proprietà | Dato di esempio |
| --- | --- | --- | --- |
| LM1 | Lunghezza > 255 | `[if FM_OK]` `[ERROR]` | Stringa di 260 caratteri validi (> 255) |
| LM2 | Lunghezza >= 1 AND <= 255 | `[if FM_OK]` `[PROPERTY LM_OK]` | `"Ciao, puoi citofonare al secondo piano quando arrivi? Grazie mille."` |

**Vincoli:** Le scelte di ciascuna categoria sono mutuamente esclusive e seguono l'ordine `IB_OK` -> `TR_OK` -> `SR_OK` -> `PN_OK` -> `ST_OK` -> `FM_OK` -> `LM_OK`.

I [Test Frame](TF_UC_B_02.md) indicano i risultati attesi.
