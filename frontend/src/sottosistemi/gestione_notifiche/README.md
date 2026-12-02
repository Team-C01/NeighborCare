# Gestione notifiche

`ElencoNotifiche` visualizza le notifiche dell'utente autenticato tramite `GET /api/notifiche`. La navigazione dell'app non lo monta ancora: il componente è pronto per l'integrazione nel punto di ingresso concordato con il team.

Il backend salva le notifiche prima di tentare un eventuale invio e-mail per `DISATTIVAZIONE_CONFERMATA`. L'invio è disabilitato per impostazione predefinita (`neighborcare.notifiche.email.enabled=false`); in questa implementazione non è incluso un provider e-mail. Abilitare la proprietà senza configurare un provider viene segnalato come invio fallito e non viene presentato come e-mail consegnata.
