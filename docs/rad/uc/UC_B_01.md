# UC_B_01 – Crea Richiesta Form

## Crea Richiesta Form

| Campo | Valore |
| --- | --- |
| Identificativo | UC_B_01 |
| Nome | CreaRichiestaForm |
| Descrizione | Il Beneficiario deve poter creare una richiesta. |
| Attore principale | Beneficiario <br/>**Interesse**: inserire una nuova richiesta nel sistema specificando tutte le informazioni necessarie affinché possa essere svolta.|
| Attori secondari | Nessuno.|
| Entry condition | Il Beneficiario ha effettuato il login all'applicazione **AND**<br/> si trova nella schermata principale. |
| Exit condition on success | La richiesta è stata creata con successo **AND**<br/> è disponibile per essere accettata dai Neighbor della comunità corrispondente. |
| Exit condition on failure | Il sistema blocca la creazione **AND**<br/> non salva alcuna richiesta **AND**<br/> mostra un messaggio di errore al Beneficiario. |
| Extension point | Nessuno.|
| Requisiti speciali | Nessuno. |

### Flusso principale
| Passo |Attore | Azione |
| --- | --- | --- |
|1|| **Beneficiario** | Il Beneficiario seleziona il pulsante per la creazione di una nuova richiesta dalla schermata principale. |
|2 | **Sistema:** | Il sistema mostra il modulo di inserimento dati per la commissione: <br/> <ul> <li>un menù a tendina “Tipologia”;</li> <li> un campo di testo “Descrizione”; </li> <li> un campo di inserimento “Luogo di Ritiro”; </li> <li> un campo di inserimento “Luogo di Consegna”;</li> <li> un campo di inserimento data “Data Ritiro”; </li> <li> un campo di inserimento data “Data Consegna”; </li> <li> un menu a tendina “Fascia oraria ritiro”; </li> <li> un menu a tendina “Fascia oraria consegna”.</ul>|
|3| **Attore:** | Il Beneficiario compila i campi del modulo. |
|4|**Sistema:**| Il sistema mostra i campi compilati.|
|5 | **Attore:** |Il Beneficiario aziona il comando di conferma richiesta.|
|6 | **Sistema:** |Il sistema convalida: <ul> <li>**Tipologia**: obbligatorio, scelta tra le voci presenti nella tendina;</li> <li>**Descrizione**: obbligatorio, non solo spazi, min 10 – max 1025 caratteri;</li> <li> **Luogo di ritiro**: obbligatorio, composto da via, numero civico e città (1–255 caratteri).</li> <li>**Luogo di consegna**: obbligatorio, composto da via, numero civico e città (1–255 caratteri). </li> <li>**Data Ritiro**: obbligatorio, GG/MM/AAAA, ≥ data odierna;</li> <li>**Data Consegna**: obbligatorio, GG/MM/AAAA, ≥ data odierna;</li> <li> **Fascia oraria ritiro**: obbligatorio, scelta della fascia oraria in un menù a tendina.</li> <li> **Fascia oraria consegna**: obbligatorio, scelta della fascia oraria in un menù a tendina. </li> </ul> i dati e registra la nuova richiesta associandole lo stato "In attesa", aggiorna la dashboard del Beneficiario e rende la commissione visibile ai Neighbor della comunità.|

### Flusso alternativo 3.a1 – Annullamento volontario

| Passo |Attore | Azione |
| --- | --- | --- |
|3.a1 | **Attore:** | Durante la compilazione del form, il Beneficiario decide di non inoltrare la richiesta e seleziona il pulsante per annullarla.|
| 3.a2 | **Sistema:**| Il sistema scarta i dati inseriti e riporta il Beneficiario alla schermata principale.|

### Flusso alternativo 6.a1 – Campi obbligatori mancanti
| Passo |Attore | Azione |
| --- | --- | --- |
| 6.a1| Sistema:| Durante la fase di convalida, il sistema rileva che uno o più campi obbligatori sono vuoti; dunque, blocca il salvataggio e mostra un messaggio di errore, ritornando allo step 2. |

### Eccezione 6.e1 – Errore di connessione
| Passo |Attore | Azione |
| --- | --- | --- |
| 6.e1|Sistema: | Durante la fase di invio, il sistema rileva l'assenza di connessione internet sul dispositivo, dunque mostra un avviso d'errore di rete, ritornando allo step 3.|

## Artefatti collegati

- [Use Case Diagram (Gestione Beneficiario)](../../modelli/rad/UCD_03.puml): attori e casi d'uso del Beneficiario.
- [Statechart Stato Richiesta](../../modelli/rad/ST_01.puml): ciclo di vita e stati dell'entità `Richiesta`.
- [Activity Diagram del sistema proposto](../../modelli/rad/AD_SistemaProposto.puml): flusso operativo end-to-end e ramo di compilazione manuale della richiesta.
- [Navigational Path Beneficiario](../../modelli/rad/NP_B.puml): navigazione tra le schermate.
- [Class Diagram SDD](../../modelli/sdd/entityClassDiagram.puml): unico riferimento per entità, attributi e metodi.
- [Dipendenze dei sottosistemi SDD](../../modelli/sdd/diagrammaSottosistemi.puml): organizzazione logica e dipendenze tra `Gestione Richieste`, `Gestione Comunità` e `Gestione Beneficiario`.
- [Deployment Diagram SDD](../../modelli/sdd/deploymentDiagram.puml): architettura di deployment dei componenti.
- [Architettura a tre livelli SDD](../../modelli/sdd/diagrammaArchitetturale.puml): suddivisione logica tra `RichiesteGUI`, `GestioneRichiesta` e `RichiestaRepository`.
- [Testing](../../modelli): 