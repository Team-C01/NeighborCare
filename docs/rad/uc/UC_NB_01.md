# UC_NB_01 – AccettaRichiesta

## AccettaRichiesta

| Campo | Valore |
| --- | --- |
| Identificativo | UC_NB_01 |
| Nome | AccettaRichiesta  |
| Descrizione | Funzione che permette al Neighbor di visualizzare le richieste di assistenza e di accettarne una per prenderla in carico.|
| Attore principale | Neighbor <br/>**Interesse**: Visualizza richieste in attesa, valutarne i dettagli parziali e accettare una di queste richieste aperte. |
| Attori secondari | Beneficiario <br/>**Interesse**: Ricevere una notifica che gli segnala l’accettazione di una sua richiesta da parte di un Neighbor.|
| Entry condition | Il Neighbor ha effettuato il login **AND** <br/>il Neighbor è verificato da un Coordinatore di una Comunità **AND** <br/>il Neighbor ha attivato la geolocalizzazione **AND** <br/>il Neighbor si trova sulla bacheca delle richieste **AND** <br/>è presente almeno una richiesta con stato “In attesa”. |
| Exit condition on success | La richiesta è assegnata al Neighbor passando dallo stato “In attesa” allo stato “Accettata”, il Beneficiario ha ricevuto una notifica generata dal sistema che lo avvisa della presa in carico della sua richiesta, il Neighbor ha la possibilità di visualizzare i dettagli completi della richiesta. |
| Exit condition on failure | Il Neighbor non accetta la richiesta. Non ci sono cambi di stato per la richiesta.|
| Extension point | Nessuno. |
| Requisiti speciali | Nessuno. |

### Flusso principale

| Passo | Attore | Azione |
| --- | --- | --- |
| 1 | **Neighbor:** | Il Neighbor, trovandosi nella bacheca delle richieste, seleziona una specifica richiesta identificata nel sistema tramite un identificativo.|
| 2 | **Sistema:** | Il sistema mostra i dettagli parziali della commissione: <ul> <li> il codice della Richiesta; </li> <li> il luogo di ritiro; </li> <li> il luogo di consegna (parziale, escludendo numero civico); </li> <li> la fascia oraria di consegna. </ul> Il numero civico e i dati personali del Beneficiario (nome e cognome) restano oscurati fino all'accettazione. |
| 3 | **Neighbor:** | Il Neighbor seleziona il pulsante “Accetta Richiesta” per confermare la presa in carico della commissione.|
| 4 | **Sistema:** | Il sistema controlla che: <ul> <li> lo stato del Neighbor sia ancora “Verificato”; </li> <li> lo stato della Richiesta sia ancora “In attesa”. </ul> Superati tutti i controlli, il sistema registra la presa in carico aggiornando lo stato della richiesta da “In attesa” ad “Accettata”, generando la notifica di tipo “Richiesta accettata” per il Beneficiario con titolo “Richiesta accettata da <nome Neighbor>”; e testo “La tua richiesta è stata accettata”. A seguito del passaggio allo stato “Accettata”, il sistema mostra al Neighbor i dettagli completi della richiesta necessari a svolgere la commissione: <ul> <li> il codice della Richiesta; </li> <li> la tipologia della Richiesta; </li> <li> la descrizione; </li> <li> il luogo di ritiro; </li> <li> il luogo di consegna (completo); </li> <li> la fascia oraria di inizio e fine consegna; </li> <li> i dati del Beneficiario (nome e cognome).|

### Flusso alternativo 3.a1 – Annulla presa in carico

| Passo | Attore | Azione |
| --- | --- | --- |
| 3.a1 | **Neighbor:** | Il Neighbor, dopo aver visualizzato i dettagli parziali, seleziona il pulsante “Annulla” per rinunciare alla presa in carico.|
| 3.a2 | **Sistema:** | Il sistema non effettua alcuna modifica (la richiesta resta in stato “In attesa” e non gli viene assegnato nessun Neighbor) e riporta il Neighbor alla bacheca delle richieste, terminando il caso d'uso. |

### Eccezione 2.e.a1 / 4.e.a1 – Commissione non più disponibile

| Passo | Attore | Azione |
| --- | --- | --- |
| 2.e.a1 / 4.e.a1 | **Sistema:** | Il sistema rileva che la richiesta non è più disponibile.|
| 2.e.a2 / 4.e.a2| **Sistema:** | Il sistema rimanda il Neighbor alla bacheca delle richieste e lo notifica del fatto che la richiesta non è più disponibile.Il sistema blocca l'operazione di accettazione, mostra un messaggio di errore relativo alla non disponibilità della richiesta e riporta il Neighbor alla bacheca delle richieste, terminando il caso d'uso. |
    
### Eccezione 4.e.b1 – Errore di connessione

| Passo | Attore | Azione |
| --- | --- | --- |
| 4.e.b1 | **Sistema:** | Il sistema riscontra un errore di rete durante la presa in carico; la transazione viene annullata mantenendo invariato lo stato della richiesta.|
| 4.e.b2| **Sistema:** | Il sistema mostra un messaggio di errore invitando il Neighbor a riprovare e lo mantiene sulla schermata di dettaglio parziale della richiesta.|
| 4.e.b3| **Neighbor:** | Il Neighbor seleziona il tasto “Nuovo tentativo”.|
| 4.e.b4| **Sistema:** | Il sistema tenta di ristabilire la connessione di rete e torna al passo 4; in caso di ulteriore fallimento di rete si ritorna al passo 4.e.b1.|

## Artefatti collegati

- [Use Case Diagram (Gestione Neighbor)](../../modelli/rad/UCD_05.puml): attori e casi d'uso del Neighbor.
- [Statechart Stato Richiesta](../../modelli/rad/ST_01.puml): ciclo di vita e stati dell'entità `Richiesta`.
- [Activity Diagram del sistema proposto](../../modelli/rad/AD_SistemaProposto.puml): flusso operativo end-to-end dal matching delle richieste alla presa in carico.
- [Navigational Path Neighbor](../../modelli/rad/NP_NB.puml): navigazione tra le schermate.
- [Class Diagram SDD](../../modelli/sdd/entityClassDiagram.puml): unico riferimento per entità, attributi e metodi.
- [Dipendenze dei sottosistemi SDD](../../modelli/sdd/diagrammaSottosistemi.puml): organizzazione logica e dipendenze tra `Gestione Neighbor`, `Gestione Richieste` e `Gestione Notifiche`.
- [Deployment Diagram SDD](../../modelli/sdd/deploymentDiagram.puml): architettura di deployment dei componenti.
- [Architettura a tre livelli SDD](../../modelli/sdd/diagrammaArchitetturale.puml): suddivisione logica tra livello di presentazione, logica applicativa e persistenza.
- [Testing](../../modelli):