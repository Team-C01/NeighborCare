# UC_C_02 – DisattivaNeighbor

## DisattivaNeighbor

| Campo | Valore |
| --- | --- |
| Identificativo | UC_C_02 |
| Nome | DisattivaNeighbor |
| Descrizione | Il Coordinatore disattiva l’account di un Neighbor con una specifica motivazione. |
| Attore principale | Coordinatore <br/>**Interesse**: mantenere elevata la qualità e la sicurezza della rete, allontanando gli utenti non più disponibili. |
| Attori secondari | Neighbor <br/>**Interesse**: ricevere una motivazione chiara riguardo alla sospensione del proprio account. |
| Entry condition | Il Coordinatore è loggato **AND**<br/> si trova nella pagina dedicata alla visualizzazione dei Neighbor “Verificati” **AND**<br/> lo stato del Neighbor da disabilitare deve essere “Verificato” **AND**<br/> il Neighbor non deve essere impegnato nel completamento di una richiesta presa in carico. |
| Exit condition on success | L’account del Neighbor è disattivato **AND**<br/> il volontario riceve una comunicazione con la motivazione. |
| Exit condition on failure | Il sistema non riesce a disattivare l’account e/o a inviare la notifica. |
| Extension point | Nessuno. |
| Requisiti speciali | Nessuno. |

### Flusso principale

| Passo | Attore | Azione |
| --- | --- | --- |
| 1 | **Coordinatore:** | Il Coordinatore cerca il profilo specifico desiderato e seleziona il comando per disattivarne l'account. |
| 2 | **Sistema:** | Il sistema apre il modulo con: <ul> <li> menù a tendina “Motivo Disattivazione” </li> <li> campo per l’inserimento di “Note/Dettagli” </li> </ul> per l'inserimento della motivazione della disattivazione. |
| 3 | **Coordinatore:** | Il Coordinatore seleziona una causale dal menu a tendina “Motivo disattivazione”, compila il campo “Note/ Dettagli motivazione” con la spiegazione estesa e clicca sul pulsante per confermare l'operazione. |
| 4 | **Sistema:** | Il sistema convalida i dati inseriti: <ul> <li> **Motivo Disattivazione:** obbligatorio, scelta tra le voci nel menù a tendina; </li> <li> **Note/Dettagli motivazione:** opzionale, min 1 - max 255 caratteri; </li> </ul> cambia lo stato del Neighbor in "Disattivato" e revoca i relativi permessi di accesso alla piattaforma. <br/>Il sistema mostra un messaggio di conferma a schermo per il Coordinatore e invia automatica un'e-mail di notifica “Disattivazione Confermata” al Neighbor contenente la motivazione della disattivazione estrapolata dai campi appena compilati. |

### Flusso alternativo 2.a1 – Neighbor già “Disattivato”

| Passo | Attore | Azione |
| --- | --- | --- |
| 2.a1 | **Sistema:** | Dopo aver selezionato il Neighbor, il sistema rileva che il suo stato risulta già “Disattivato”. |
| 2.a2 | **Coordinatore:** | Il Coordinatore torna indietro alla pagina di visualizzazione Neighbor “Verificati”. |

### Eccezione 4.e1 – Errore nella modifica dello stato

| Passo | Attore | Azione |
| --- | --- | --- |
| 4.e1 | **Sistema:** | Al passo 4, il sistema visualizza un messaggio di errore segnalando al Coordinatore che si è verificato un problema nella modifica dello stato del Neighbor. |
| 4.e2 | **Sistema:** | Il sistema termina con insuccesso e reindirizza alla pagina di visualizzazione Neighbor “Verificati”. |

## Artefatti collegati

- [Use Case Diagram (Gestione Coordinatore)](../../modelli/rad/UCD_04.puml): attori e casi d'uso del Coordinatore.
- [Statechart Stato Neighbor](../../modelli/rad/ST_03.puml): transizioni di stato dell'account Neighbor.
- [Navigational Path Coordinatore](../../modelli/rad/NP_C.puml): navigazione tra le schermate.
- [Class Diagram SDD](../../modelli/sdd/entityClassDiagram.puml): unico riferimento per entità, attributi e metodi.
- [Dipendenze dei sottosistemi SDD](../../modelli/sdd/diagrammaSottosistemi.puml): organizzazione logica e dipendenze tra `Gestione Neighbor`, `Gestione Utenti`, `Gestione Richieste` e `Gestione Notifiche`.
- [Deployment Diagram SDD](../../modelli/sdd/deploymentDiagram.puml): architettura di deployment dei componenti.
- [Architettura a tre livelli SDD](../../modelli/sdd/diagrammaArchitetturale.puml): suddivisione logica tra livello di presentazione, logica applicativa e persistenza.
- [Testing](../../modelli):