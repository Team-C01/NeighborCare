# UC_C_01 – Verifica Nuovo Neighbor

## Verifica Nuovo Neighbor

| Campo | Valore |
| --- | --- |
| Identificativo | UC_C_01 |
| Nome | Verifica Nuovo Neighbor |
| Descrizione | Il Coordinatore verifica un nuovo Utente registrato come Neighbor, confermando la sua partecipazione alla comunità. |
| Attore principale | Coordinatore <br/>**Interesse**: assicurarsi che solo persone fidate e idonee entrino a far parte della rete di assistenza locale. |
| Attori secondari | Neighbor <br/>**Interesse**: ricevere l’approvazione da parte del Coordinatore per iniziare ad operare. |
| Entry condition | Il Coordinatore è loggato **AND**<br/> ha aperto la pagina di visualizzazione Neighbor “In attesa di verifica”. |
| Exit condition on success | L’account del Neighbor passa allo stato “Verificato” **AND**<br/> può operare sulla piattaforma. |
| Exit condition on failure | Il sistema non registra la verifica. |
| Extension point | Nessuno. |
| Requisiti speciali | Nessuno. |

### Flusso principale

| Passo | Attore | Azione |
| --- | --- | --- |
| 1 | **Coordinatore:** | Il Coordinatore seleziona un Neighbor dall’elenco per analizzarne i dati. |
| 2 | **Sistema:** | Il sistema mostra il profilo e i dettagli forniti dal Neighbor in fase di registrazione. |
| 3 | **Coordinatore:** | Il Coordinatore utilizza il comando per verificare il Neighbor, confermandone la partecipazione alla rete. |
| 4 | **Sistema:** | Il sistema mostra una schermata per confermare o annullare la verifica. |
| 5 | **Coordinatore:** | Il Coordinatore utilizza il comando per confermare la partecipazione del Neighbor alla Comunità. |
| 6 | **Sistema:** | Il sistema aggiorna lo stato del Neighbor a “Verificato” e lo rimuove dalla lista dei nuovi iscritti. |
| 7 | **Sistema:** | Il sistema mostra un messaggio di conferma al Coordinatore e genera una notifica “Verifica confermata” per il Neighbor. |

### Flusso alternativo 3.a1 – Rifiuto della verifica

| Passo | Attore | Azione |
| --- | --- | --- |
| 3.a1 | **Coordinatore:** | Il Coordinatore riscontra incongruenze nei dati e seleziona il comando per rifiutare la registrazione del Neighbor. |
| 3.a2 | **Sistema:** | Il sistema registra il rifiuto, cambia lo stato dell’account in “Rifiutato” e genera una notifica “Neighbor Rifiutato” per il Neighbor del mancato superamento della verifica. |

### Eccezione 2.e1 – Errore nel caricamento dei dettagli

| Passo | Attore | Azione |
| --- | --- | --- |
| 2.e1 | **Sistema:** | Il sistema mostra un messaggio di errore che segnala al Coordinatore che si è verificato un problema nel caricamento dei dati. |
| 2.e2 | **Sistema:** | Il sistema termina con insuccesso e reindirizza all’elenco dei Neighbor. |

### Eccezione 6.e1 – Errore nella modifica dello stato

| Passo | Attore | Azione |
| --- | --- | --- |
| 6.e1 | **Sistema:** | Il sistema mostra un messaggio di errore segnalando al Coordinatore che si è verificato un problema nella modifica dello stato del Neighbor. |
| 6.e2 | **Sistema:** | Il sistema termina con insuccesso e reindirizza al profilo con i dettagli forniti dal Neighbor. |

## Artefatti collegati

- [Use Case Diagram (Gestione Coordinatore)](../../modelli/rad/UCD_04.puml): attori e casi d'uso del Coordinatore.
- [Statechart Stato Neighbor](../../modelli/rad/ST_03.puml): transizioni di stato dell'account Neighbor.
- [Navigational Path Coordinatore](../../modelli/rad/NP_C.puml): navigazione tra le schermate.
- [Class Diagram SDD](../../modelli/sdd/entityClassDiagram.puml): unico riferimento per entità, attributi e metodi.
- [Dipendenze dei sottosistemi SDD](../../modelli/sdd/diagrammaSottosistemi.puml): organizzazione logica e dipendenze tra `Gestione Neighbor`, `Gestione Comunità`, `Gestione Utenti` e `Gestione Notifiche`.
- [Deployment Diagram SDD](../../modelli/sdd/deploymentDiagram.puml): architettura di deployment dei componenti.
- [Architettura a tre livelli SDD](../../modelli/sdd/diagrammaArchitetturale.puml): suddivisione logica tra livello di presentazione, logica applicativa e persistenza.
- [Testing](../../modelli):