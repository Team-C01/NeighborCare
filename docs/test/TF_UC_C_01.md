# Test Frame — UC_C_01

Fonti: [UC_C_01 – Verifica Nuovo Neighbor](../rad/uc/UC_C_01.md) e [Category Partition](CP_UC_C_01.md).

## Test Frame derivati (`TC_C_02`)

Precondizione comune: il Coordinatore ha effettuato il login alla piattaforma, si trova nella sezione *"Elenco Neighbor in Attesa"* e intende verificare la richiesta di partecipazione di un candidato Neighbor. Azione comune: selezionare (se previsto dal frame) il candidato Neighbor dall'elenco, cliccare sul pulsante *"Verifica Neighbor"* e confermare cliccando su *"Conferma Verifica"*.

| ID frame | Scelta CP | Input | Risultato atteso | Fonte UC |
| --- | --- | --- | --- | --- |
| TC_C_02.1 | SN1, ST0 | `Codice Neighbor`: `NULL` | La verifica del Neighbor non va a buon fine poiché non è stato selezionato alcun profilo Neighbor valido; il sistema blocca l'operazione, non altera i dati sul database e mostra un messaggio di errore. | Entry Condition, Passo 1 (Exit Condition: On failure) |
| TC_C_02.2 | SN2, ST1 | `Codice Neighbor`: `NB0012`, `Stato Neighbor`: `VERIFICATO` | La verifica del Neighbor non va a buon fine poiché lo stato corrente del profilo selezionato è diverso da `IN_ATTESA_DI_VERIFICA`; il sistema impedisce la transizione di stato e mostra un messaggio di errore al Coordinatore. | Entry Condition, Passo 6 / 6.e1 (Exit Condition: On failure) |
| TC_C_02.3 | SN2, ST2 | `Codice Neighbor`: `NB0012`, `Stato Neighbor`: `IN_ATTESA_DI_VERIFICA` | Lo stato dell'account `NB0012` passa da `IN_ATTESA_DI_VERIFICA` a `VERIFICATO`, vengono abilitate le autorizzazioni operative per il ruolo Neighbor, il profilo viene rimosso dall'elenco dei Neighbor in attesa, il sistema mostra il messaggio *"Account del Neighbor attivato e impostato su Verificato con successo"* e genera una notifica di attivazione per il Neighbor. | Passi 1–7 (Exit Condition: On success) |