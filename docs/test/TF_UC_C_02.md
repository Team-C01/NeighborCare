# Test Frame — UC_C_02

Fonti: [UC_C_02 – Disattiva Neighbor](../rad/uc/UC_C_02.md) e [Category Partition](CP_UC_C_02.md).

## Test Frame Approvati

Precondizione comune: il Coordinatore è loggato e si trova nella pagina dedicata alla visualizzazione dei Neighbor *“Verificati”*.  
Azione comune: selezionare il comando per disattivare l'account del Neighbor, compilare i campi del modulo e cliccare sul pulsante per confermare l'operazione.

| ID frame | Scelta CP | Input | Risultato atteso | Fonte UC |
| --- | --- | --- | --- | --- |
| TF_C_02_01 | `SN1, ST0, CC0, SM0, LN0` | `ID Neighbor: NULL` | Errore: Nessun Neighbor selezionato. Il sistema blocca l'operazione, non altera i dati sul database e visualizza un messaggio di errore. | Passo 1 |
| TF_C_02_02 | `SN2, ST1, CC0, SM0, LN0` | `ID Neighbor: NB0012`, `Stato Neighbor: DISATTIVATO` | Errore: Lo stato del Neighbor risulta diverso da `VERIFICATO` (es. già `DISATTIVATO`). Il sistema impedisce la disattivazione e mostra un messaggio di errore. | Entry Condition, Flusso alt. 2.a1 |
| TF_C_02_03 | `SN2, ST2, CC1, SM2, LN2` | `ID Neighbor: NB0012`, `Stato: VERIFICATO`, `Commissioni in carico: 1`, `Motivo: Dimissioni volontarie / Trasferimento`, `Note: NULL` | Errore: Il Neighbor è impegnato nel completamento di una richiesta presa in carico. Il sistema blocca la disattivazione e visualizza un messaggio di errore. | Entry Condition |
| TF_C_02_04 | `SN2, ST2, CC2, SM1, LN2` | `ID Neighbor: NB0012`, `Stato: VERIFICATO`, `Commissioni in carico: 0`, `Motivo: NULL`, `Note: NULL` | Errore: Motivo disattivazione obbligatorio non selezionato (note assenti). Il sistema impedisce il salvataggio e mostra un messaggio di errore. | Passo 4 |
| TF_C_02_05 | `SN2, ST2, CC2, SM2, LN1` | `ID Neighbor: NB0012`, `Stato: VERIFICATO`, `Commissioni in carico: 0`, `Motivo: Dimissioni volontarie / Trasferimento`, `Note: stringa > 255 caratteri` | Errore: Il campo *“Note/Dettagli motivazione”* supera la lunghezza massima di 255 caratteri. Il sistema blocca l'operazione e visualizza un messaggio di errore. | Passo 4 |
| TF_C_02_06 | `SN2, ST2, CC2, SM2, LN2` | `ID Neighbor: NB0012`, `Stato: VERIFICATO`, `Commissioni in carico: 0`, `Motivo: Dimissioni volontarie / Trasferimento`, `Note: NULL` | Corretto: Lo stato dell'account `NB0012` passa a `DISATTIVATO` (note assenti), vengono revocati i permessi di accesso, mostrato un messaggio di conferma a schermo e inviata l'e-mail di notifica *“Disattivazione Confermata”* al Neighbor. | Passi 1–4 |
| TF_C_02_07 | `SN2, ST2, CC2, SM2, LN3` | `ID Neighbor: NB0012`, `Stato: VERIFICATO`, `Commissioni in carico: 0`, `Motivo: Dimissioni volontarie / Trasferimento`, `Note: "Trasferimento in un'altra città per motivi lavorativi"` | Corretto: Lo stato dell'account `NB0012` passa a `DISATTIVATO` (note presenti), vengono revocati i permessi di accesso, mostrato un messaggio di conferma a schermo e inviata l'e-mail di notifica *“Disattivazione Confermata”* al Neighbor. | Passi 1–4 |
