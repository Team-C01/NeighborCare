# UC_B_03 – Crea Richiesta IA

## Crea Richiesta IA

| Campo | Valore |
| --- | --- |
| Identificativo | UC_B_03 |
| Nome | Crea Richiesta IA |
| Descrizione | Funzione del sistema che permette al Beneficiario di creare una richiesta utilizzando linguaggio naturale tramite tecnologia speech-to-text. |
| Attore principale | Beneficiario <br/>**Interesse**: inserire rapidamente e facilmente una richiesta di assistenza senza dover digitare manualmente i campi. |
| Attori secondari | Nessuno. |
| Entry condition | Il Beneficiario ha effettuato il login **AND**<br/> si trova nella sezione di inserimento di una nuova richiesta. |
| Exit condition on success | Il sistema compila correttamente il form della richiesta partendo dall'audio **AND**<br/> il Beneficiario conferma **AND**<br/> la richiesta viene pubblicata. |
| Exit condition on failure | La richiesta non viene creata (es. audio incomprensibile, elaborazione fallita) **AND**<br/> il Beneficiario viene invitato a riprovare o a procedere con l'inserimento manuale. |
| Extension point | Nessuno. |
| Requisiti speciali | Nessuno. |

### Flusso principale

| Passo | Attore | Azione |
| --- | --- | --- |
| 1 | **Beneficiario:** | Il Beneficiario attiva il comando per l'inserimento vocale (microfono). |
| 2 | **Sistema:** | Il sistema verifica che il permesso di accesso al microfono risulti Concesso. In caso positivo, si pone in ascolto e avvia la registrazione dell'audio in ingresso. |
| 3 | **Beneficiario:** | Il Beneficiario descrive a voce i campi del form e ferma la registrazione. |
| 4 | **Sistema:** | Il sistema verifica che l'audio in ingresso non sia vuoto e rispetti la durata \[max 2 minuti], lo converte in testo tramite speech-to-text/IA ed estrae i campi controllando che siano validi: <ul> <li>**Tipologia**: obbligatorio, scelta tra le voci presenti nella tendina;</li> <li>**Descrizione**: obbligatorio, non solo spazi, min 10 – max 1025 caratteri;</li> <li>**Luogo di ritiro**: obbligatorio, composto da Via, numero civico e città (1–255 caratteri);</li> <li>**Luogo di consegna**: obbligatorio, composto da Via, numero civico e città (1–255 caratteri);</li> <li>**Data Ritiro**: obbligatorio, GG/MM/AAAA, ≥ data odierna;</li> <li>**Data Consegna**: obbligatorio, GG/MM/AAAA, ≥ data odierna;</li> <li>**Fascia oraria ritiro**: obbligatorio, scelta della fascia oraria in un menù a tendina;</li> <li>**Fascia oraria consegna**: obbligatorio, scelta della fascia oraria in un menù a tendina.</li> </ul> Infine mostra al Beneficiario il riepilogo della richiesta precompilata. |
| 5 | **Beneficiario:** | Il Beneficiario verifica i dati proposti e utilizza il comando per confermare e pubblicare la richiesta. |
| 6 | **Sistema:** | Il sistema esegue la validazione finale di tutti i campi della richiesta (secondo le stesse regole di obbligatorietà, formato e coerenza del passo 4), salva la richiesta, la rende disponibile in bacheca per i Neighbor e mostra un messaggio di conferma al Beneficiario. |

### Flusso alternativo 5.a1 – Modifica Manuale

| Passo | Attore | Azione |
| --- | --- | --- |
| 5.a1 | **Beneficiario:** | Il Beneficiario, leggendo il riepilogo generato dall'IA al passo 4, nota un'inesattezza e decide di modificare manualmente il campo errato (tipologia, descrizione, luogo di ritiro e di consegna, data o fascia oraria). |
| 5.a2 | **Sistema:** | Il sistema valida i campi modificati verificando le medesime condizioni di obbligatorietà, formato, lunghezza e coerenza definite al passo 4 (allineate a UC_B_01). Se tutti i campi sono validi, aggiorna il riepilogo a schermo e richiede una nuova conferma. |
| 5.a3 | **Beneficiario:** | Il Beneficiario verifica i dati corretti e utilizza il comando per confermare l'invio (il flusso riprende dal passo 6). |

### Eccezione 2.e1 – Permesso Microfono Negato

| Passo | Attore | Azione |
| --- | --- | --- |
| 2.e1 | **Sistema:** | Al passo 2 il sistema rileva che il permesso di accesso al microfono è Negato o non concesso. |
| 2.e2 | **Sistema:** | Il sistema mostra un messaggio di errore spiegando che è necessario abilitare il microfono e propone all'utente di concedere il permesso o di passare alla compilazione manuale. |
| 2.e3 | **Beneficiario:** | Il Beneficiario sceglie se abilitare il permesso e riprovare (il flusso riprende dal passo 1) oppure passare alla compilazione manuale (il sistema apre [UC_B_01 – Crea Richiesta Form](UC_B_01.md) e il caso d'uso termina senza creare la richiesta). |

### Eccezione 4.e1 – Audio Non Valido o Incomprensibile

| Passo | Attore | Azione |
| --- | --- | --- |
| 4.e1 | **Sistema:** | Al passo 4 l'audio risulta vuoto, fuori dai limiti di durata \[2 minuti], incomprensibile per il motore speech-to-text, oppure l'IA non riesce a estrarre valori validi per uno o più campi obbligatori (tipologia, descrizione, luoghi, data, fascia oraria). |
| 4.e2 | **Sistema:** | Il sistema mostra un messaggio di errore specificando il problema (audio non valido oppure campi mancanti/non riconosciuti) e invita l'utente a registrare nuovamente il messaggio vocale o a passare alla compilazione manuale. |
| 4.e3 | **Beneficiario:** | Il Beneficiario sceglie se ripetere la registrazione vocale oppure procedere con la compilazione manuale. |
| 4.e4 | **Sistema \[Nuova registrazione]:** | Il sistema consente di ripetere la registrazione. Il flusso riprende dal passo 1. |
| 4.e5 | **Sistema \[Compilazione manuale]:** | Il sistema apre il modulo previsto da [UC_B_01 – Crea Richiesta Form](UC_B_01.md). Il presente caso d'uso termina senza creare la richiesta. |

### Eccezione 4.f1 – API IA non disponibile

| Passo | Attore | Azione |
| --- | --- | --- |
| 4.f1 | **Sistema:** | L’API IA non risulta disponibile. |
| 4.f2 | **Sistema:** | Il sistema mostra un messaggio di errore e invita l'utente a passare alla compilazione manuale. |
| 4.f3 | **Beneficiario:** | Il Beneficiario procede con la compilazione manuale. |
| 4.f4 | **Sistema \[Compilazione manuale]:** | Il sistema apre il modulo previsto da [UC_B_01 – Crea Richiesta Form](UC_B_01.md). Il presente caso d'uso termina senza creare la richiesta. |

## Artefatti collegati

- [Use Case Diagram (Gestione Beneficiario)](../../modelli/rad/UCD_03.puml): attori e casi d'uso del Beneficiario.
- [Statechart Stato Richiesta](../../modelli/rad/ST_01.puml): ciclo di vita e stati dell'entità `Richiesta`.
- [Activity Diagram del sistema proposto](../../modelli/rad/AD_SistemaProposto.puml): flusso operativo end-to-end e ramo di inserimento vocale con fallback manuale.
- [Navigational Path Beneficiario](../../modelli/rad/NP_B.puml): navigazione tra le schermate.
- [Class Diagram SDD](../../modelli/sdd/entityClassDiagram.puml): unico riferimento per entità, attributi e metodi.
- [Dipendenze dei sottosistemi SDD](../../modelli/sdd/diagrammaSottosistemi.puml): organizzazione logica e dipendenze tra `Gestione Richieste` e `Gestione Servizi Esterni`.
- [Deployment Diagram SDD](../../modelli/sdd/deploymentDiagram.puml): architettura di deployment dei componenti e comunicazione verso il `Server Esterno`.
- [Architettura a tre livelli SDD](../../modelli/sdd/diagrammaArchitetturale.puml): suddivisione logica tra `RichiesteGUI`, `ServiziGUI`, `GestioneRichiesta` e `GestioneServizi`.
- [Testing](../../modelli):