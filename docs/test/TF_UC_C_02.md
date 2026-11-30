# Test Frame — UC_C_02

Fonti: [UC_C_02](../rad/uc/UC_C_02.md) e [Category Partition](CP_UC_C_02.md).

## Test Frame Approvati

Precondizione comune: il Coordinatore ha effettuato il login alla piattaforma e si trova nella sezione *“Elenco Neighbor in Attesa”*.  
Azione comune: avviare la procedura di verifica cliccando su *“Verifica Neighbor”* e confermare su *“Conferma Verifica”*.

| ID frame | Scelta CP | Input | Risultato atteso |
| --- | --- | --- | --- |
| TC_C_02.1 | `SN1, ST0` | `ID Neighbor: NULL` | Errore: Nessun Neighbor selezionato. Il sistema blocca l'operazione, non altera i dati sul database e visualizza un messaggio di errore. |
| TC_C_02.2 | `SN2, ST1` | `ID Neighbor: NB0012`, `Stato Neighbor: VERIFICATO` | Errore: Stato del Neighbor errato (diverso da `IN_ATTESA_DI_VERIFICA`). Il sistema impedisce la transizione di stato e mostra un messaggio di errore al Coordinatore. |
| TC_C_02.3 | `SN2, ST2` | `ID Neighbor: NB0012`, `Stato Neighbor: IN_ATTESA_DI_VERIFICA` | Corretto: Lo stato dell'account `NB0012` passa da `IN_ATTESA_DI_VERIFICA` a `VERIFICATO`, vengono abilitate le autorizzazioni operative, il profilo viene rimosso dall'elenco in attesa, viene mostrato *“Account del Neighbor attivato e impostato su Verificato con successo”* e generata una notifica di attivazione per il Neighbor. |
