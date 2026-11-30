# Category Partition — UC_B_02

Fonte: [UC_B_02 – Utilizzo Chat](../rad/uc/UC_B_02.md) (Requisito: `RF_B_15`; Test Plan: `TC_B_15`).

## Parametro: Beneficiario

**Categoria IB: Identificazione Beneficiario**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| IB1 | Beneficiario = `NULL` `[ERROR]` | `NULL` |
| IB2 | Beneficiario != `NULL` `[PROPERTY IB_OK]` | `BN0005` |

## Parametro: Richiesta

**Categoria TR: Titolarità Richiesta**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| TR0 | Non applicabile (Beneficiario non autenticato o Richiesta non selezionata) `[Alias0]` | `N/A` |
| TR1 | Richiesta non creata dal Beneficiario autenticato `[ERROR]` | `BN0009` (con Beneficiario `BN0005`) |
| TR2 | Richiesta creata dal Beneficiario autenticato `[if IB_OK, SR_OK]` | `BN0005` |

**Categoria SR: Selezione Richiesta**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| SR1 | Richiesta selezionata = `NULL` `[ERROR]` | `NULL` |
| SR2 | Richiesta selezionata != `NULL` `[PROPERTY SR_OK]` | `REQ-25122027-0150` |

**Categoria PN: Presa in Carico Neighbor**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| PN0 | Non applicabile (nessuna Richiesta selezionata) `[Alias0]` | `N/A` |
| PN1 | Nessun Neighbor assegnato alla richiesta `[ERROR]` | `NULL` |
| PN2 | Neighbor verificato assegnato alla richiesta `[if SR_OK]` | `NB0012` |

**Categoria ST: Stato Richiesta**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| ST0 | Non applicabile (nessuna Richiesta selezionata) `[Alias0]` | `N/A` |
| ST1 | Stato != `ACCETTATA`, `RITIRATA` o `CONSEGNATA` `[ERROR]` | `COMPLETATA` |
| ST2 | Stato = `ACCETTATA`, `RITIRATA` o `CONSEGNATA` `[if SR_OK]` | `ACCETTATA` |

## Parametro: Messaggio

**Categoria FM: Formato Messaggio**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| FM1 | Messaggio = `NULL`, vuoto (`Lunghezza == 0`) o composto da soli spazi `[ERROR]` | `"       "` |
| FM2 | Messaggio != `NULL` e contenente caratteri validi `[PROPERTY FM_OK]` | `"Ciao, puoi citofonare al secondo piano quando arrivi? Grazie mille."` |

**Categoria LM: Lunghezza Messaggio**

| ID scelta | Scelta | Dato di esempio |
| --- | --- | --- |
| LM0 | Non applicabile (messaggio `NULL`, vuoto o composto da soli spazi) `[Alias0]` | `N/A` |
| LM1 | Lunghezza > 255 `[ERROR]` | `"Ciao Marco, grazie mille per aver ACCETTATA la mia richiesta! Quando arrivi sotto il portone prova pure a citofonare al secondo piano interno quattro, se non dovessi rispondere subito lasciami pure un messaggio qui in chat che scendo io direttamente a ritirare."` (262 caratteri) |
| LM2 | Lunghezza >= 1 AND <= 255 `[if FM_OK]` | `"Ciao, puoi citofonare al secondo piano quando arrivi? Grazie mille."` (67 caratteri) |

**Vincoli:**
- Le scelte all'interno di ciascuna categoria sono mutuamente esclusive.
- Quando si verifica `SR1` (`[ERROR]`), non esiste una richiesta su cui verificare titolarità, assegnatario o stato, quindi `TR`, `PN` e `ST` assumono valore non applicabile (`TR0`, `PN0`, `ST0`).
- Quando si verifica `IB1` (`[ERROR]`), non è possibile confrontare l'identità del Beneficiario con il titolare della richiesta (`TR0`).
- Quando si verifica `FM1` (`[ERROR]`), la lunghezza massima non viene valutata (`LM0`).

I [Test Frame](TF_UC_B_02.md) indicano i risultati attesi.