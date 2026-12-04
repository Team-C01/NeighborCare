
# Test Frame — UC_NB_01

Fonti: [UC_NB_01 – AccettaRichiesta](../rad/uc/UC_NB_01.md) e [Category Partition](CP_UC_NB_01.md).

## Test Frame (TC_NB_06)

Fixture comuni: predisposizione di dati sintetici per il Neighbor `NB0012` e la richiesta `REQ-03062027-0120`.

Le precondizioni e le azioni sono specificate singolarmente per ciascun frame, poiché alcuni test verificano proprio il mancato soddisfacimento delle precondizioni dell'Use Case.

| ID frame | Scelta CP | Precondizioni | Input | Azione | Risultato atteso | Fonte UC |
| --- | --- | --- | --- | --- | --- | --- |
| TC_NB_06.1 | IN1, SN0, GL0, SR2, ST2 | Non è presente una sessione autenticata. La richiesta esiste ed è in stato `IN_ATTESA`. | `Codice Neighbor`: `NULL`<br>`Codice Richiesta`: `REQ-03062027-0120` | Il soggetto tenta di accedere alla bacheca delle richieste. | **Errore: Account non autenticato.** Il sistema blocca l'accesso e richiede l'autenticazione, reindirizzando alla schermata di login. Nessuna assegnazione o modifica della richiesta viene effettuata. | UC_NB_01 (Entry Condition) |
| TC_NB_06.2 | IN2, SN1, GL2, SR2, ST2 | Il Neighbor è autenticato, inizialmente verificato e con geolocalizzazione attiva. Accede alla bacheca e visualizza la richiesta. Prima della conferma, il suo stato viene modificato in `IN_ATTESA_DI_VERIFICA`. | `Codice Neighbor`: `NB0012`<br>`Stato Neighbor`: `IN_ATTESA_DI_VERIFICA` al momento della conferma<br>`Geolocalizzazione`: `ATTIVA`<br>`Codice Richiesta`: `REQ-03062027-0120`<br>`Stato Richiesta`: `IN_ATTESA` | Il Neighbor seleziona "Accetta Richiesta". | **Errore: Neighbor non verificato.** Il sistema rileva che lo stato del Neighbor è diverso da `VERIFICATO`, blocca l'accettazione e non assegna la richiesta. Lo stato rimane `IN_ATTESA` e non viene generata alcuna notifica. | UC_NB_01 (Passo 4) |
| TC_NB_06.3 | IN2, SN2, GL1, SR2, ST2 | Il Neighbor è autenticato e verificato, ma non ha attivato la geolocalizzazione. La richiesta esiste ed è in stato `IN_ATTESA`. | `Codice Neighbor`: `NB0012`<br>`Stato Neighbor`: `VERIFICATO`<br>`Geolocalizzazione`: `DISATTIVA`<br>`Codice Richiesta`: `REQ-03062027-0120` | Il Neighbor tenta di accedere alla bacheca delle richieste. | **Errore: Geolocalizzazione non attiva.** Il sistema impedisce l'accesso al flusso di presa in carico e mostra un messaggio che invita ad abilitare la geolocalizzazione. Nessuna assegnazione o modifica della richiesta viene effettuata. | UC_NB_01 (Entry Condition) |
| TC_NB_06.4 | IN2, SN2, GL2, SR2, ST2 | Il Neighbor è autenticato, verificato e ha attivato la geolocalizzazione. La richiesta è in stato `IN_ATTESA`. | `Codice Neighbor`: `NB0012`<br>`Stato Neighbor`: `VERIFICATO`<br>`Geolocalizzazione`: `ATTIVA`<br>`Codice Richiesta`: `REQ-03062027-0120`<br>`Stato Richiesta`: `IN_ATTESA` | Il Neighbor accede alla bacheca, seleziona la richiesta e visualizza i dettagli parziali, senza confermare l'accettazione. | **Corretto: Visualizzazione dei dettagli parziali.** Il sistema mostra il codice della Richiesta, il luogo di ritiro, il luogo di consegna parziale (senza numero civico) e la fascia oraria di consegna. I dati personali del Beneficiario e i numeri civici rimangono nascosti. La richiesta resta in stato `IN_ATTESA` e non viene assegnata ad alcun Neighbor. Non vengono effettuati confronti geografici o temporali. | UC_NB_01 (Passi 1–2) |
| TC_NB_06.5 | IN2, SN2, GL2, SR1, ST0 | Il Neighbor è autenticato, verificato e ha attivato la geolocalizzazione. Non è stata selezionata alcuna richiesta. | `Codice Neighbor`: `NB0012`<br>`Stato Neighbor`: `VERIFICATO`<br>`Geolocalizzazione`: `ATTIVA`<br>`Codice Richiesta`: `NULL` | Il Neighbor tenta di accedere ai dettagli o confermare una richiesta senza fornire un identificativo valido. | **Errore: Richiesta non selezionata.** Il sistema impedisce l'operazione perché non è stata selezionata alcuna richiesta valida. Nessuna richiesta viene assegnata e nessun dato viene modificato. | UC_NB_01 (Passo 1) |
| TC_NB_06.6 | IN2, SN2, GL2, SR2, ST1 | Il Neighbor è autenticato, verificato e ha attivato la geolocalizzazione. La richiesta è inizialmente in stato `IN_ATTESA`. Dopo la sua visualizzazione, un altro Neighbor la prende in carico. | `Codice Neighbor`: `NB0012`<br>`Stato Neighbor`: `VERIFICATO`<br>`Geolocalizzazione`: `ATTIVA`<br>`Codice Richiesta`: `REQ-03062027-0120`<br>`Stato iniziale`: `IN_ATTESA`<br>`Stato al momento della conferma`: `ACCETTATA` | Il Neighbor tenta di accettare la richiesta dopo che è stata presa in carico da un altro Neighbor. | **Errore: Commissione non più disponibile.** Il sistema blocca l'accettazione, mostra un messaggio di errore e riporta il Neighbor alla bacheca. L'assegnazione esistente non viene sovrascritta e non viene generata una seconda notifica. | UC_NB_01 (Eccezione 2.e.a1 / 4.e.a1) |
| TC_NB_06.7 | IN2, SN2, GL2, SR2, ST2 | Il Neighbor è autenticato, verificato e ha attivato la geolocalizzazione. La richiesta è in stato `IN_ATTESA` e non è assegnata ad altri Neighbor. | `Codice Neighbor`: `NB0012`<br>`Stato Neighbor`: `VERIFICATO`<br>`Geolocalizzazione`: `ATTIVA`<br>`Codice Richiesta`: `REQ-03062027-0120`<br>`Stato Richiesta`: `IN_ATTESA`<br>`Nome Neighbor`: `NomeNeighbor` | Il Neighbor seleziona la richiesta, visualizza i dettagli parziali e clicca su "Accetta Richiesta". | **Corretto: Presa in carico registrata.** La richiesta passa da `IN_ATTESA` ad `ACCETTATA` e viene assegnata univocamente al Neighbor `NB0012`. Il sistema genera una notifica di tipo `RICHIESTA_ACCETTATA` per il Beneficiario, con titolo `Richiesta accettata da NomeNeighbor` e testo `La tua richiesta è stata accettata`. Il Neighbor assegnatario visualizza i dettagli completi: codice, tipologia, descrizione, luogo di ritiro, luogo di consegna completo, fasce orarie e nome e cognome del Beneficiario. | UC_NB_01 (Passi 1–4, Exit Condition on success) |

## Copertura aggiuntiva degli scenari alternativi ed eccezionali

I sette frame precedenti costituiscono la baseline `TC_NB_06.1–TC_NB_06.7`.

I seguenti scenari devono essere verificati mediante copertura automatica aggiuntiva.

### Annullamento della presa in carico

Precondizione: il Neighbor è autenticato, verificato, ha attivato la geolocalizzazione e visualizza i dettagli parziali di una richiesta in stato `IN_ATTESA`.

Azione: il Neighbor seleziona il pulsante "Annulla".

Risultato atteso:
- Il sistema riporta il Neighbor alla bacheca.
- La richiesta rimane in stato `IN_ATTESA`.
- Non viene assegnato alcun Neighbor.
- Non viene generata alcuna notifica.

Fonte: UC_NB_01 (Flusso alternativo 3.a1–3.a2).

### Errore di connessione e nuovo tentativo

Precondizione: il Neighbor è autenticato, verificato, ha attivato la geolocalizzazione e visualizza i dettagli parziali di una richiesta in stato `IN_ATTESA`.

Azione: il Neighbor conferma l'accettazione; durante il salvataggio viene simulato un errore di connessione. Successivamente ripristina la connessione e seleziona "Nuovo tentativo".

Risultato atteso:
- La transazione del primo tentativo viene annullata.
- Lo stato e l'assegnatario della richiesta rimangono invariati.
- Non viene generata alcuna notifica parziale.
- Il Neighbor rimane sulla schermata dei dettagli parziali.
- Il sistema mostra un messaggio di errore.
- Il nuovo tentativo consente di completare l'accettazione senza duplicare assegnazioni o notifiche.

Fonte: UC_NB_01 (Eccezione 4.e.b1–4.e.b4).

### Accettazione concorrente

Precondizione: due Neighbor autenticati, verificati e con geolocalizzazione attiva visualizzano contemporaneamente la stessa richiesta in stato `IN_ATTESA`.

Azione: entrambi tentano di accettare la stessa richiesta.

Risultato atteso:
- Soltanto un'accettazione va a buon fine.
- La richiesta ha un unico Neighbor assegnatario.
- Lo stato passa una sola volta ad `ACCETTATA`.
- Viene generata una sola notifica al Beneficiario.
- Il secondo Neighbor riceve un messaggio relativo alla non disponibilità della commissione.

Fonte: UC_NB_01 (Passo 4) e requisiti di concorrenza dell'Issue #81.

### Verifica della privacy dei dettagli completi

Precondizione: una richiesta è stata accettata e assegnata a un Neighbor.

Azione: un Neighbor diverso dall'assegnatario tenta di accedere ai dettagli completi della richiesta.

Risultato atteso:
- Il sistema nega l'accesso.
- Non vengono restituiti indirizzi completi o dati personali del Beneficiario.
- Soltanto il Neighbor assegnatario può visualizzare i dettagli completi.

Fonte: requisiti di privacy e autorizzazione dell'Issue #81.
