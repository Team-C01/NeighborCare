# Documentazione NeighborCare

La documentazione di NeighborCare raccoglie gli artefatti di analisi, progettazione e testing del sistema. È organizzata per documento di riferimento e fase del ciclo di sviluppo, mantenendo la tracciabilità tra requisiti, modelli progettuali e verifiche.

I documenti RAD e SDD, adottati dal team come baseline progettuale, costituiscono i riferimenti ufficiali per lo sviluppo. Il DPD completa la documentazione descrivendo i design pattern adottati.

## 1. Documenti di riferimento

| Documento | Descrizione |
| --- | --- |
| [RAD — Requirements Analysis Document](rad/C01_RAD.pdf) | Analisi dei requisiti funzionali e non funzionali, attori, casi d'uso, scenari, interazioni e mockup dell'interfaccia. |
| [SDD — Software Design Document](sdd/C01_SDD.pdf) | Progettazione architetturale, Three-Tier, sottosistemi, dipendenze, componenti, persistenza, deployment e Class Diagram ristrutturato. |
| [DPD — Design Pattern Document](dpd/DPD.md) | Documentazione dei pattern Adapter, Facade, Singleton e Strategy, con motivazioni progettuali e riferimenti alle classi coinvolte. |

## 2. Analisi dei requisiti — RAD

La documentazione di analisi descrive il comportamento atteso del sistema e le interazioni tra attori e applicazione.

| Artefatto | Contenuto |
| --- | --- |
| [Casi d'uso](rad/uc/) | Specifiche dei casi d'uso, attori coinvolti, precondizioni, flussi principali, alternative e postcondizioni. |
| [Modelli UML di analisi](modelli/rad/) | Diagrammi di Use Case, Sequence, Statechart, Activity e Navigational Path, a supporto della descrizione dei requisiti. |

Per i riferimenti completi ai requisiti, agli scenari e ai mockup consultare il [RAD](rad/C01_RAD.pdf).

## 3. Progettazione architetturale — SDD

La documentazione di progettazione descrive la struttura interna del sistema, la suddivisione delle responsabilità e le modalità di interazione tra i componenti.

| Artefatto | Contenuto |
| --- | --- |
| [Modelli UML di progettazione](modelli/sdd/) | Diagrammi delle dipendenze tra sottosistemi, architettura a livelli e deployment. |
| Class Diagram ristrutturato | Modello delle classi e delle relazioni da utilizzare come riferimento per l'implementazione, disponibile nell'SDD. |

Il Class Diagram ristrutturato dell'SDD costituisce il riferimento per le entità e le relazioni da implementare. Per i dettagli architetturali consultare il [SDD](sdd/C01_SDD.pdf).

## 4. Design Pattern — DPD

Il Design Pattern Document descrive le soluzioni progettuali adottate per organizzare e rendere estendibili i componenti applicativi.

| Pattern | Diagramma UML |
| --- | --- |
| Adapter | [adapter.puml](modelli/dpd/adapter.puml) |
| Facade | [facade.puml](modelli/dpd/facade.puml) |
| Singleton | [singleton.puml](modelli/dpd/singleton.puml) |
| Strategy | [strategy.puml](modelli/dpd/strategy.puml) |

Per motivazioni, applicazioni e riferimenti progettuali consultare il [DPD](dpd/DPD.md).

## 5. Testing

La documentazione di testing supporta la progettazione delle verifiche e la tracciabilità tra requisiti e risultati attesi.

| Artefatto | Contenuto |
| --- | --- |
| [Category Partition](test/) | Progettazione dei test attraverso categorie, scelte e vincoli sugli input. |
| [Test Frame](test/) | Definizione delle condizioni di esecuzione, degli input e dei risultati attesi per i casi di test. |

I documenti di testing devono mantenere il collegamento con i casi d'uso e i requisiti verificati.

## 6. Guide operative e convenzioni

| Documento | Contenuto |
| --- | --- |
| [Workflow di sviluppo](agentic-workflow-iterazioni.md) | Organizzazione delle fasi di pianificazione, implementazione, testing e revisione, gestione delle Issue e Pull Request. |
| [Convenzioni di progetto](../AGENTS.md) | Architettura di riferimento, stack tecnologico, organizzazione dei sottosistemi, convenzioni di naming e regole operative. |
| [README principale](../README.md) | Presentazione del progetto, tecnologie utilizzate, configurazione e istruzioni di avvio. |

## 7. Manutenzione e tracciabilità

La documentazione deve evolvere coerentemente con il sistema e con le decisioni approvate dal team.

- **Coerenza con le fonti:** ogni artefatto progettuale deve rispettare requisiti, identificativi e contratti definiti nei documenti ufficiali.
- **Tracciabilità:** collegare i casi d'uso ai rispettivi Sequence Diagram, Class Diagram, modelli architetturali e artefatti di testing.
- **Aggiornamento:** le modifiche a codice, modelli e documentazione devono essere coordinate e sottoposte a revisione.
- **Versionamento:** utilizzare file versionati e permalink GitHub nelle Issue e nelle Pull Request per identificare gli artefatti interessati.
- **Baseline:** le revisioni dei documenti RAD e SDD devono essere concordate e approvate dal team, preservando la versione ufficiale adottata.

Le convenzioni architetturali e le responsabilità operative sono definite in [AGENTS.md](../AGENTS.md).