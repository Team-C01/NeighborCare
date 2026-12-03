# UC_B_02 – UtilizzaChatBeneficiario

## UtilizzaChatBeneficiario

| Campo | Valore |
| --- | --- |
| Identificativo | UC_B_02 |
| Nome | UtilizzaChatBeneficiario|
| Descrizione | Il Beneficiario deve poter utilizzare la chat con il Neighbor. |
| Attore principale | Beneficiario <br/>**Interesse**: utilizzare la chat per comunicare eventuali informazioni aggiuntive al Neighbor. |
| Attori secondari | Neighbor <br/>**Interesse**: scambiare messaggi con il Beneficiario per chiedere informazioni o segnalare eventuali anomalie. |
| Entry condition | Il Beneficiario ha effettuato il login all'applicazione **AND**<br/> esiste una richiesta attiva creata dal Beneficiario **AND**<br/> un Neighbor ha accettato la richiesta. |
| Exit condition on success | Il messaggio inviato dal Beneficiario viene salvato dal sistema **AND**<br/> viene recapitato al Neighbor generando una notifica. |
| Exit condition on failure | Il sistema mantiene il testo digitato nel campo di composizione **AND**<br/> mostra un messaggio di errore al Beneficiario, lasciando lo stato della richiesta e la cronologia della chat inalterati. |
| Extension point | Nessuno. |
| Requisiti speciali | Nessuno. |

### Flusso principale

| Passo | Attore | Azione |
| --- | --- | --- |
| 1 | **Beneficiario:** | Il Beneficiario seleziona la propria richiesta attiva dalla schermata principale per visualizzarne le informazioni e ne apre la chat integrata.|
| 2 | **Sistema:** | Il sistema abilita il campo di inserimento testo “Messaggio” per la commissione selezionata.|
| 3 | **Beneficiario:** | Il Beneficiario scrive il messaggio e aziona il comando di invio|
| 4 | **Sistema:** | Il sistema convalida: <ul> <li>**Messaggio**: obbligatorio, non solo spazi, min 1 – max 255 caratteri;</li> </ul> lo registra, aggiorna la vista della chat del Beneficiario e invia una notifica di “Messaggio ricevuto” al Neighbor. <br/>Il sistema aggiorna la schermata di chat del Neighbor e gli mostra il nuovo messaggio ricevuto.|

### Flusso alternativo 1.a1 – Consultazione cronologia

| Passo | Attore | Azione |
| --- | --- | --- |
| 1.a1 | **Beneficiario:** | Il Beneficiario apre la chat solo per rileggere le informazioni o le istruzioni precedentemente scambiate con il Neighbor.|
| 1.a2 | **Sistema:** | Il sistema mostra l'elenco completo dei messaggi inviati e ricevuti fino a quel momento.|

### Flusso alternativo 2.a1 – Chiusura manuale chat

| Passo | Attore | Azione |
| --- | --- | --- |
| 2.a1 | **Beneficiario:** | Dopo aver digitato un testo, il Beneficiario decide di non inviare più il messaggio e seleziona il pulsante per uscire dalla chat/tornare indietro. |
| 2.a2 | **Sistema:** | Il sistema mostra l'elenco completo dei messaggi inviati e ricevuti fino a quel momento e una bozza del messaggio non inviato. |
| 2.a3 | **Sistema:** | Il sistema mostra la pagina di dettagli della richiesta associata alla chat. |

### Eccezione 4.e1 – Errore di connessione

| Passo | Attore | Azione |
| --- | --- | --- |
| 4.e1 | **Sistema:** | Durante la fase di invio del messaggio, il sistema rileva l’assenza di connessione internet sul dispositivo del Beneficiario. <br/>Il sistema mostra un avviso d'errore e contrassegna il messaggio con un'icona di errore, consentendo al Beneficiario di riprovare l'invio. |

### Eccezione 3.e1 – Invio messaggio vuoto

| Passo | Attore | Azione |
| --- | --- | --- |
| 3.e1 | **Beneficiario:** | Il Beneficiario tenta di azionare il pulsante di invio senza aver digitato alcun testo nella casella di composizione. |
| 3.e2 | **Sistema:** | Il sistema blocca l'operazione mantenendo il pulsante di invio disabilitato o mostrando un avviso visivo. |

## Artefatti collegati

- [Use Case Diagram (Gestione Beneficiario)](../../modelli/rad/UCD_03.puml): attori e casi d'uso del Beneficiario.
- [Activity Diagram del sistema proposto](../../modelli/rad/AD_SistemaProposto.puml): flusso operativo end-to-end dell'assistenza.
- [Navigational Path Beneficiario](../../modelli/rad/NP_B.puml): navigazione tra le schermate.
- [Class Diagram SDD](../../modelli/sdd/entityClassDiagram.puml): unico riferimento per entità, attributi e metodi.
- [Dipendenze dei sottosistemi SDD](../../modelli/sdd/diagrammaSottosistemi.puml): organizzazione logica e dipendenze tra `Gestione Comunicazione`, `Gestione Richieste` e `Gestione Notifiche`.
- [Deployment Diagram SDD](../../modelli/sdd/deploymentDiagram.puml): architettura di deployment dei componenti.
- [Architettura a tre livelli SDD](../../modelli/sdd/diagrammaArchitetturale.puml): suddivisione logica tra livello di presentazione, logica applicativa e persistenza.
- [Testing](../../modelli):