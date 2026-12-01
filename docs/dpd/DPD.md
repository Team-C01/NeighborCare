# Design Pattern Document — NeighborCare

## Adapter

**Fonti:** DPD (v1.0 - 25/11/2026), §2.1, pp. 7-8; SDD (v1.0 - 23/11/2026) §3.2 (*Gestione Richieste*, *Gestione Servizi Esterni*), p. 10; §3.2.1, p. 11; §3.2.2 (`RichiestaService`, `IAService`), p. 12; §3.3.1 (*API esterna*), p. 15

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

[Diagramma UML Adapter](../modelli/dpd/adapter.puml)

## Facade

**Fonti:** DPD (v1.0 - 25/11/2026), §2.2, pp. 9-10; SDD (v1.0 - 23/11/2026), §3.1 (*Presentation Tier* e *Application Tier*), p. 10; §3.2.2, pp. 11-12; §3.2.3, p. 13; §3.3 e §3.3.1 (*Progressive Web App* e *Business Logic*), p. 15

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

[Diagramma UML Facade](../modelli/dpd/facade.puml)

## Singleton

**Fonti:** DPD (v1.0 - 25/11/2026), §2.3, pp. 11-12; SDD (v1.0 - 23/11/2026), §3.1 (*Data Tier*), p. 10; §3.2.3 (*Repository* del *Data Tier*), p. 14; §3.3 e §3.3.1 (*JDBC* e *PostgreSQL*), p. 15; §4.1 (*Gestione dei dati persistenti*), p. 16

**Nome:** Singleton (Gestione connessione al *Data Tier*)

**Tipologia:** **Pattern Creazionale** *(Object Singleton, basato sul controllo dell’istanza)*

**Problema e motivazione**

In NeighborCare, il livello dei dati (*Data Tier*) si appoggia al DBMS relazionale PostgreSQL per la persistenza delle informazioni. Aprire e gestire connessioni o istanze multiple e non coordinate verso il database da vari punti dell'applicazione causerebbe spreco di risorse, duplicazioni e difficoltà nel coordinare l'accesso concorrente a una risorsa condivisa. È quindi necessario garantire che esista un'unica istanza di gestione della risorsa e che sia accessibile in modo controllato da tutta l'applicazione.

**Soluzione**

Per garantire una singola istanza e un unico punto di accesso globale alla risorsa condivisa, si applica il pattern Singleton introducendo una classe dedicata con costruttore privato e un metodo statico di accesso che restituisce sempre la medesima istanza, inizializzandola una sola volta quando necessario. In questo modo, viene centralizza la gestione del pool di connessioni verso PostgreSQL, evitando duplicazioni e coordinando in modo efficiente l'accesso alle risorse condivise.

**Mappatura Pattern-Classi**

- **Singleton («Singleton») - DatabaseConnectionPool** — Classe che definisce un'operazione statica (*+getInstance(): DatabaseConnectionPool*) per consentire ai client di accedere alla propria istanza unica, mantiene al proprio interno un riferimento statico all'unica istanza (*-instance: DatabaseConnectionPool*) e gestisce il pool di connessioni verso **PostgreSQL**.
- **Client («Client») - Componenti di accesso ai dati / Repository del Data Tier** — Componenti che richiedono l'accesso alle connessioni **PostgreSQL** invocando *DatabaseConnectionPool.getInstance()* anziché istanziare autonomamente nuove connessioni.

[Diagramma UML Singleton](../modelli/dpd/singleton.puml)

## Strategy

**Fonti:** DPD (v1.0 - 25/11/2026), §2.4, pp. 13-15; SDD (v1.0 - 23/11/2026), §3.2 (*Gestione Utenti*, *Gestione Neighbor*, *Gestione Comunità*, *Gestione Richieste*, *Gestione Comunicazione*), p. 10; §3.2.2 (`RegistrazioneService`, `NeighborService`, `ComunitaService`, `RichiestaService`, `MessaggioService`), pp. 11-12; §4.2 (`UtenteRegistrato`, `Neighbor`, `Messaggio`, `Richiesta`), p. 17

**Nome:** Strategy (Validazione dei Campi di Input)

**Tipologia:** **Pattern** **Comportamentale** *(Object Strategy, basato su aggregazione)*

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

[Diagramma UML Strategy](../modelli/dpd/strategy.puml)
