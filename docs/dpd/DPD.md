# Design Pattern Document — NeighborCare

## Informazioni sul documento

| Campo | Valore |
|---|---|
| Riferimento | Progetto NeighborCare |
| Versione | 1.0 |
| Data | 25/11/2026 |
| Destinatario | Prof.ssa Filomena Ferrucci, Prof. Fabio Palomba |
| Presentato da | Team NeighborCare - C01 |
| Approvato da | Da definire |

## Revision History

| Data | Versione | Descrizione | Autori |
|---|---|---|---|
| 24/11/2026 | 0.1 | Struttura preliminare | Tutto il Team |
| 24/11/2026 | 0.2 | Aggiunti Capitolo Introduttivo e Adapter | Varricchio G., Ambrosio M.. |
| 25/11/2026 | 0.3 | Aggiunti Facade e Singleton | Cappetti F., Amiranda D. |
| 25/11/2026 | 0.4 | Aggiunta Singleton e glossario | Varricchio G., Ambrosio M. |
| 25/11/2026 | 1.0 | Revisione documento | Bussola R. |

## Sommario

- [1. Introduzione](#1-introduzione)
  - [1.1 Scopo del Documento](#11-scopo-del-documento)
  - [1.2 Metodologia di descrizione dei Design Pattern](#12-metodologia-di-descrizione-dei-design-pattern)
  - [1.3 Definizioni, acronimi e abbreviazioni](#13-definizioni-acronimi-e-abbreviazioni)
  - [1.4 Riferimenti](#14-riferimenti)
  - [1.5 Panoramica del documento](#15-panoramica-del-documento)
- [2. Design Pattern](#2-design-pattern)
  - [2.1 Adapter](#21-adapter)
    - [2.1.1 Struttura (UML)](#211-struttura-uml)
  - [2.2 Facade](#22-facade)
    - [2.2.1 Struttura (UML)](#221-struttura-uml)
  - [2.3 Singleton](#23-singleton)
    - [2.3.1 Struttura (UML)](#231-struttura-uml)
  - [2.4 Strategy](#24-strategy)
    - [2.4.1 Struttura (UML)](#241-struttura-uml)
- [3. Glossario](#3-glossario)

# 1. Introduzione

NeighborCare è la piattaforma digitale ideata da *Prossima Digitale S.R.L.* per supportare associazioni, cooperative sociali, enti del Terzo Settore e amministrazioni locali nella promozione e gestione coordinata delle comunità. La soluzione offre alle organizzazioni una piattaforma per coordinare e ottimizzare la rete di assistenza della comunità, dando la possibilità ai cittadini che necessitano di piccolo supporto quotidiano non sanitario di comunicare facilmente con una rete di volontari verificati e attivi sul territorio.

## 1.1 Scopo del Documento

L'obiettivo del documento è fornire al team una guida strutturata e rigorosa per risolvere problemi ricorrenti di progettazione orientata agli oggetti, garantendo:

- il basso accoppiamento e alta coesione tra i componenti dell'Application Tier;
- l'aderenza ai Design Goals stabiliti nel SDD;
- un’efficace gestione delle attività di manutenzione del sistema.

## 1.2 Metodologia di descrizione dei Design Pattern

Per garantire uniformità espositiva e chiarezza architetturale, ogni design pattern individuato all'interno di questo documento viene descritto secondo una scheda standard articolata nelle seguenti sottosezioni:

1. **Nome:** denominazione ufficiale del pattern secondo la letteratura *Gang of Four (GoF)* associata al contesto applicativo specifico in NeighborCare.
2. **Tipologia:** classificazione del pattern in base al suo scopo (*Creazionale*, *Strutturale* o *Comportamentale*) e al relativo ambito (*Class* o *Object*).
3. **Problema e motivazione:** analisi dello scenario progettuale specifico all'interno dell'architettura di NeighborCare da cui emerge la necessità progettuale.
4. **Soluzione:** spiegazione dettagliata di come il pattern risolve il problema evidenziato, esplicitando la mappatura tra i ruoli astratti del pattern e le classi concrete (*Entity*, *Control*, *Boundary* / *Service*) di NeighborCare, unitamente ai principali vantaggi architetturali ottenuti.
5. **Mappatura Pattern-Classi:** associazione tra i ruoli astratti previsti dalla struttura del pattern e le classi o interfacce concrete di NeighborCare, specificando le responsabilità assunte da ciascun partecipante.
6. **Struttura (UML):** rappresentazione grafica mediante *Class Diagram* (con annotazione degli stereotipi e dei ruoli del pattern).

## 1.3 Definizioni, acronimi e abbreviazioni

- **B:** Beneficiario
- **C**: Coordinatore
- **NB**: Neighbor
- **DP**: Design Pattern
- **DPD:** Design Pattern Document
- **ODD**: Object Design Document
- **RAD**: Requirement Analysis Document
- **SDD**: System Design Document

## 1.4 Riferimenti

1. Statement of Work del Progetto NeighborCare – *Emanuele Iovane & Antonio Caiazzo*.
2. Business Case del Progetto NeighborCare - *Emanuele Iovane & Antonio Caiazzo*.
3. Object-Oriented Software Engineering (Using UML, Patterns, and Java) Third Edition - *Bernd Bruegge & Allen H. Dutoit.*
4. Requirement Analysis Document del Progetto NeighborCare – *Team C01*
5. System Design Document del Progetto NeighborCare – *Team C01*

## 1.5 Panoramica del documento

Il presente documento è strutturato nel modo seguente:

- **Introduzione:** Definisce lo scopo del sistema **NeighborCare**, lo scopo di questo documento e una struttura standard nella definizione dei Design Pattern
- **Design Pattern:** Illustra i Design Pattern individuati con relative descrizioni, motivazioni e diagrammi.
- **Glossario:** Elenca i termini tecnici specifici del dominio e della progettazione software utilizzati nel documento.

# 2. Design Pattern

## 2.1. Adapter

**Nome:** Adapter (Integrazione del Servizio di Intelligenza Artificiale)

**Tipologia:** **Pattern Strutturale** (*Object Adapter*, basato su aggregazione)

**Problema e motivazione**

Uno degli obiettivi principali di NeighborCare è garantire un'elevata accessibilità ai Beneficiari, spesso persone anziane o con ridotta mobilità, semplificando la creazione delle richieste di assistenza tramite l'inserimento vocale in linguaggio naturale. All'interno dell'architettura *Three-Tier*, il sottosistema  *Gestione Richieste* deve poter inviare una registrazione audio in formato binario *(byte[])* e ottenere in risposta i dati strutturati della commissione. Per disaccoppiare la logica di business da uno specifico fornitore esterno, il sottosistema *Gestione Servizi Esterni* definisce il contratto astratto IAService con il metodo *inviaAudio(audio: byte[])*. Tuttavia, le API di un generico servizio IA di terze parti (ExternalIAServiceAPI) espongono firme, strutture dati di input (*AudioPayload*) e formati di risposta grezzi (*RawIAResponse*) incompatibili con quelli attesi dal dominio applicativo di NeighborCare.

**Soluzione**

Per colmare l'incompatibilità tra le interfacce e isolare il core applicativo dal provider esterno, si applica il pattern Object Adapter introducendo la classe ExternalIAAdapter, che implementa l'interfaccia di dominio IAService e incapsula tramite aggregazione un'istanza di ExternalIAServiceAPI. Quando RichiestaService invoca *inviaAudio(audio: byte[])*, ExternalIAAdapter si occupa di:

1. incapsulare il flusso binario *byte[]* in un oggetto *AudioPayload* compatibile con l'API esterna;
2. delegare l'elaborazione al client esterno invocando *externalClient.processAudio(payload)*;
3. ricevere la risposta grezza (*RawIAResponse*) e convertirla tramite il metodo privato *mapResponseToDTO(response: RawIAResponse)* in un oggetto *DatiRichiestaDTO* direttamente utilizzabile dal dominio.

In questo modo, l'eventuale sostituzione o aggiornamento del servizio IA esterno richiede esclusivamente la modifica o l'aggiunta di un nuovo adapter, lasciando completamente inalterata la logica di RichiestaService.

**Mappatura Pattern-Classi**

- **Client («Client») - RichiestaService** — Componente di servizio che orchestra la creazione vocale tramite *+creaRichiestaConIA(audio: byte[])*: Richiesta, dipendendo esclusivamente dall'interfaccia **IAService** e utilizzando il *DatiRichiestaDTO* restituito per costruire l'entità Richiesta.
- **Target («Client Interface») - IAService** — Interfaccia di dominio che stabilisce il contratto atteso dal sistema *(+inviaAudio(audio: byte[]): DatiRichiestaDTO)*.
- **Adapter («Adapter») - ExternalIAAdapter** — Classe concreta che realizza **IAService** mantiene il riferimento -externalClient: ExternalIAServiceAPI, adatta l'audio in AudioPayload e trasforma tramite -mapResponseToDTO(response: RawIAResponse): DatiRichiestaDTO la risposta esterna nel DTO di dominio.
- **Adaptee («Service») - ExternalIAServiceAPI** — Interfaccia/client del servizio esterno di Intelligenza Artificiale che espone l'operazione nativa +processAudio(payload: AudioPayload): RawIAResponse.

### 2.1.1 Struttura (UML)

[Diagramma UML Adapter](../modelli/dpd/adapter.puml)

## 2.2. Facade

**Nome:** Facade (Interazione tra *Presentation Tier* e *Application Tier*)

**Tipologia:** **Pattern Strutturale** *(Object Facade, basato su associazione e delega)*

**Problema e motivazione**

Nell'architettura *Three-Tier* di NeighborCare, il livello di presentazione (*Presentation Tier*, composto dagli oggetti Boundary) ha bisogno di interagire con le funzionalità del livello di logica applicativa (*Application Tier*, composto da Control). Esporre direttamente le singole classi e operazioni interne del sottosistema applicativo verso le interfacce renderebbe l'interazione più complessa da gestire e aumenterebbe l'accoppiamento tra il *Presentation Tier* e le componenti interne dell'*Application Tier*, rendendo più onerosa la manutenzione e l'evoluzione del sistema.

**Soluzione**

Per semplificare l'accesso alle componenti del sottosistema applicativo e ridurre l'accoppiamento tra *Presentation Tier* e *Application Tier*, si applica il pattern Facade introducendo una classe facciata che espone un'interfaccia unificata e di alto livello verso le Boundary e coordina le chiamate verso le componenti interne dell'*Application Tier*. In questo modo, i componenti del *Presentation Tier* comunicano tramite un punto di accesso semplificato e disaccoppiato dalla complessità interna del sottosistema applicativo, facilitando la manutenibilità e l'evoluzione del codice.

**Mappatura Pattern-Classi**

- **Client («Client») - Componenti del Presentation Tier** — Oggetti di interfaccia che interagiscono con l'utente e delegano le operazioni applicative tramite l'interfaccia unificata esposta dalla **Facade** senza dipendere direttamente dalle singole classi interne del livello applicativo.
- **Facade («Facade») - ApplicationFacade** — Classe di facciata che fornisce un'interfaccia semplificata e di alto livello verso il *Presentation Tier* e inoltra le richieste alle componenti appropriate dell'*Application Tier*.
- **Subsystem Classes («Subsystem») - Componenti dell'Application Tier** — Insieme delle classi di logica di business e di dominio che implementano le singole operazioni del sottosistema, coordinate dalla **Facade** ma ignare del **Client**.

### 2.2.1 Struttura (UML)

[Diagramma UML Facade](../modelli/dpd/facade.puml)

## 2.3. Singleton

**Nome:** Singleton (Gestione connessione al *Data Tier*)

**Tipologia:** **Pattern Creazionale** *(Object Singleton, basato sul controllo dell’istanza)*

**Problema e motivazione**

In NeighborCare, il livello dei dati (*Data Tier*) si appoggia al DBMS relazionale PostgreSQL per la persistenza delle informazioni. Aprire e gestire connessioni o istanze multiple e non coordinate verso il database da vari punti dell'applicazione causerebbe spreco di risorse, duplicazioni e difficoltà nel coordinare l'accesso concorrente a una risorsa condivisa. È quindi necessario garantire che esista un'unica istanza di gestione della risorsa e che sia accessibile in modo controllato da tutta l'applicazione.

**Soluzione**

Per garantire una singola istanza e un unico punto di accesso globale alla risorsa condivisa, si applica il pattern Singleton introducendo una classe dedicata con costruttore privato e un metodo statico di accesso che restituisce sempre la medesima istanza, inizializzandola una sola volta quando necessario. In questo modo, viene centralizza la gestione del pool di connessioni verso PostgreSQL, evitando duplicazioni e coordinando in modo efficiente l'accesso alle risorse condivise.

**Mappatura Pattern-Classi**

- **Singleton («Singleton») - DatabaseConnectionPool** — Classe che definisce un'operazione statica (*+getInstance(): DatabaseConnectionPool*) per consentire ai client di accedere alla propria istanza unica, mantiene al proprio interno un riferimento statico all'unica istanza (*-instance: DatabaseConnectionPool*) e gestisce il pool di connessioni verso **PostgreSQL**.
- **Client («Client») - Componenti di accesso ai dati / Repository del Data Tier** — Componenti che richiedono l'accesso alle connessioni **PostgreSQL** invocando *DatabaseConnectionPool.getInstance()* anziché istanziare autonomamente nuove connessioni.

### 2.3.1 Struttura (UML)

[Diagramma UML Singleton](../modelli/dpd/singleton.puml)

## 2.4. Strategy

**Nome:** Strategy (Validazione dei Campi di Input)

**Tipologia:** **Pattern** **Comportamentale** *(Object Strategy, basato su composizione)*

**Problema e motivazione**

All'interno di NeighborCare, numerosi flussi operativi richiedono la convalida di campi eterogenei inseriti dagli utenti prima del salvataggio nel sistema. In particolare, nel sottosistema Gestione Utenti (RegistrazioneService), durante la registrazione di un nuovo Neighbor o Beneficiario, è necessario verificare la presenza dei campi obbligatori, la correttezza formale dell'indirizzo e-mail e la robustezza della password. Analogamente, in altri moduli come la creazione delle richieste, occorre validare ulteriori vincoli specifici, tra cui la correttezza delle fasce orarie e la compilazione dei campi richiesti. Implementare tutte le regole di controllo direttamente all'interno dei servizi applicativi mediante lunghi blocchi condizionali (if-else o switch e comprometterebbe la leggibilità del codice).

**Soluzione**

Per incapsulare e rendere intercambiabili i diversi algoritmi di controllo, si adotta il pattern Strategy. Ogni regola di validazione viene isolata in una propria classe concreta che implementa l'interfaccia comune ValidationStrategy, mentre l'esecuzione del controllo viene delegata a un contesto riutilizzabile (ValidatoreCampo). Durante il flusso di registrazione (es. *registrazioneNeighbor(...)*, RegistrazioneService configura dinamicamente ValidatoreCampo passando di volta in volta la strategia adeguata al campo da verificare tramite *setStrategia(...)* e invocando *eseguiValidazione(valore).* Questo approccio consente di:

1. Riutilizzare le stesse strategie di validazione (come CampoObbligatorioStrategy o FasciaOrariaValidationStrategy) in più sottosistemi di NeighborCare;
2. Aggiungere nuove regole di validazione (es. codice documento o numero di telefono) introducendo semplicemente una nuova classe concreta senza modificare ValidatoreCampo né i servizi client;
3. Testare in modo isolato ciascun criterio di validazione.

**Mappatura Pattern-Classi**

- **Client («Client») - RegistrazioneService** — Componente applicativo del sottosistema Gestione Utenti che, nell'esecuzione di *+registrazioneNeighbor(...)*, seleziona le strategie necessarie, le imposta nel contesto e invoca la validazione dei dati ricevuti.
- **Context («Context») - ValidatoreCampo** — Classe che mantiene un riferimento alla strategia corrente (*strategia*: **ValidationStrategy**), ne permette la sostituzione a run-time mediante *+setStrategia(strategia: ValidationStrategy)* e delega il controllo tramite *+eseguiValidazione(valore: String): boolean.*
- **Strategy («Strategy») - ValidationStrategy** — Interfaccia comune che definisce il contratto per tutti gli algoritmi di validazione mediante il metodo *+valida(valore: String): boolean.*
- **ConcreteStrategy («ConcreteStrategy») - EmailValidationStrategy, PasswordValidationStrategy, CampoObbligatorioStrategy, FasciaOrariaValidationStrategy** — Classi concrete che implementano l'interfaccia **ValidationStrategy**, ciascuna incapsulando la logica specifica:
  - **EmailValidationStrategy:** incapsula la verifica dell'attributo email dell'entità UtenteRegistrato. E’ necessario per il sottosistema GestioneUtenti perché l’indirizzo e-mail viene usato per autenticazione, canale di invio comunicazioni, notifica via mail
  - **PasswordValidationStrategy:** verifica che la password inserita dall'utente rispetti i requisiti minimi di sicurezza (lunghezza e composizione dei caratteri)
  - **CampoObbligatorioStrategy:** controlla che un dato testuale o documentale non sia nullo o composto da soli spazi. Esso è usato per i campi del form in Gestione Richieste, per non far inviare messaggi vuoti in Gestione Comunicazioni e per l’inserimento obbligatorio di una motivazione in Gestione Neighbor
  - **FasciaOrariaValidationStrategy:** verifica la validità formale e temporale degli intervalli orari associati a dataRitiro e dataConsegna nell'entità Richiesta. Viene usata sia nel sottosistema Gestione Richieste per impedire la creazione di commissioni con fasce orarie non valide o incoerenti che in Gestione Comunità per abbinare un Neighbor a una richiesta entro i tempo stabiliti.

### 2.4.1 Struttura (UML)

[Diagramma UML Strategy](../modelli/dpd/strategy.puml)

# 3. Glossario

| Termine | Definizione |
|---|---|
| Utente | La persona generica che interagisce con il sistema. |
| Beneficiario | La persona che interagisce con la piattaforma per creare la richiesta e necessita della commissione. |
| Neighbor | Cittadino della comunità che offre supporto e riceve le richieste di commissione solo a seguito della verifica da parte dell'organizzazione. |
| Coordinatore | L'amministratore per conto dell'ente che verifica i volontari, gestisce le anomalie e supervisiona stato e andamento del sistema. |
| Comunità | Una rete locale costituita da vari Neighbor gestiti da un solo Coordinatore per conto di un’associazione/ente. |
| Richiesta | Domanda di supporto per lo svolgimento di una commissione inserita nel sistema da un Beneficiario, che specifica luogo, fascia temporale e tipologia dell'attività. |