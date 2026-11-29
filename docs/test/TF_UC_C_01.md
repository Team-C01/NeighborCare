# Test Frame — UC_C_01 (TC_C_02)

Fonti: [UC_C_01 – Verifica Nuovo Neighbor](../rad/uc/UC_C_01.md) e [Category Partition](CP_UC_C_01.md).

## Test Frame derivati

Precondizione comune: il Coordinatore ha effettuato il login alla piattaforma e si trova nella sezione *"Elenco Neighbor in Attesa"* per verificare la richiesta di partecipazione di un candidato Neighbor.  
Azione comune: selezionare (se previsto dal frame) il candidato Neighbor dall'elenco, cliccare sul pulsante *"Verifica Neighbor"* e confermare cliccando su *"Conferma Verifica"*.

| ID frame | Scelta CP | Input | Risultato atteso | Fonte UC |
| --- | --- | --- | --- | --- |
| TC_C_02.1 | SN1 | `ID Neighbor`: `NULL` | La verifica non va a buon fine perché nessun candidato Neighbor è stato selezionato; il sistema impedisce l'operazione e mostra un messaggio di errore al Coordinatore. | Entry Condition, Passo 1 (Exit Condition: On failure) |
| TC_C_02.2 | SN2, ST1 | `ID Neighbor`: `NB0008`, `Stato Neighbor`: `VERIFICATO` (diverso da `IN_ATTESA_DI_VERIFICA`) | La verifica del Neighbor non va a buon fine poiché lo stato corrente del profilo selezionato è diverso da `IN_ATTESA_DI_VERIFICA`. Il sistema impedisce la transizione di stato e mostra un messaggio di errore al Coordinatore. | Entry Condition, Passo 6 / 6.e1 (Exit Condition: On failure) |
| TC_C_02.3 | SN2, ST2 | `ID Neighbor`: `NB0012`, `Stato Neighbor`: `IN_ATTESA_DI_VERIFICA` | Il sistema aggiorna lo stato del Neighbor a `VERIFICATO`, lo rimuove dalla lista dei nuovi iscritti, mostra un messaggio di conferma al Coordinatore e genera la notifica *"Verifica confermata"* per il Neighbor. | Passi 1–7 (Exit Condition: On success) |