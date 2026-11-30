# Test Frame — UC_C_01

Fonti: [UC_C_01 – Verifica Nuovo Neighbor](../rad/uc/UC_C_01.md) e [Category Partition](CP_UC_C_01.md).

## Test Frame Approvati

Precondizione comune: il Coordinatore ha effettuato il login e ha aperto la pagina di visualizzazione Neighbor *“In attesa di verifica”*.  
Azione comune: selezionare il profilo Neighbor, azionare il comando per verificare il Neighbor e confermare la partecipazione alla Comunità.

| ID frame | Scelta CP | Input | Risultato atteso | Fonte UC |
| --- | --- | --- | --- | --- |
| TF_C_01_01 | `SN1, ST0` | `ID Neighbor: NULL` | Errore: Nessun Neighbor selezionato. Il sistema blocca l'operazione, non altera i dati sul database e visualizza un messaggio di errore. | Entry Condition, Passo 1 |
| TF_C_01_02 | `SN2, ST1` | `ID Neighbor: NB0022`, `Stato Neighbor: VERIFICATO` | Errore: Stato del Neighbor errato (diverso da `IN_ATTESA_DI_VERIFICA`). Il sistema impedisce la transizione di stato e mostra un messaggio di errore al Coordinatore. | Entry Condition, Passo 6 |
| TF_C_01_03 | `SN2, ST2` | `ID Neighbor: NB0022`, `Stato Neighbor: IN_ATTESA_DI_VERIFICA` | Corretto: Lo stato dell'account `NB0022` passa a `VERIFICATO`, il profilo viene rimosso dalla lista dei nuovi iscritti, il sistema mostra un messaggio di conferma al Coordinatore e genera la notifica *“Verifica confermata”* per il Neighbor. | Passi 1–7 |
