package it.unisa.neighborcare.sottosistemi.gestione_comunicazione.service;

import java.time.LocalDateTime;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.neighborcare.model.dao.MessaggioDAO;
import it.unisa.neighborcare.model.entity.Messaggio;
import it.unisa.neighborcare.model.entity.Notifica;
import it.unisa.neighborcare.model.entity.TipoNotifica;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.EsitoInvioNotifica;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.NotificaService;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.UtenteAutenticato;

@Service
public class MessaggioService {
    private final ChatService chatService;
    private final MessaggioDAO messaggioDAO;
    private final NotificaService notificaService;

    public MessaggioService(
        ChatService chatService,
        MessaggioDAO messaggioDAO,
        NotificaService notificaService
    ) {
        this.chatService = chatService;
        this.messaggioDAO = messaggioDAO;
        this.notificaService = notificaService;
    }

    @Transactional
    public Messaggio inviaMessaggio(
        Integer idRichiesta,
        String testo,
        Authentication authentication
    ) {
        validaTesto(testo);
        ChatAccesso accesso = chatService.ottieniChat(idRichiesta, authentication);
        if (accesso.solaLettura()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La chat è disponibile solo in lettura");
        }
        if (authentication == null
            || !(authentication.getPrincipal() instanceof UtenteAutenticato utente)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        Messaggio messaggio = new Messaggio();
        messaggio.setTesto(testo);
        messaggio.setDataOra(LocalDateTime.now());
        messaggio.setIdMittente(utente.getIdUtente());
        if (!accesso.chat().aggiungiMessaggio(messaggio)) {
            throw new IllegalArgumentException("Messaggio non valido");
        }
        messaggioDAO.inserisci(messaggio);

        Integer destinatario = utente.getIdUtente().equals(accesso.richiesta().getIdBeneficiario())
            ? accesso.richiesta().getIdNeighbor()
            : accesso.richiesta().getIdBeneficiario();
        Notifica notifica = new Notifica();
        notifica.setTitolo("Nuovo messaggio");
        notifica.setTesto("Hai ricevuto un nuovo messaggio per la richiesta "
            + accesso.richiesta().getCodiceRichiesta());
        notifica.setTipoNotifica(TipoNotifica.MESSAGGIO_RICEVUTO);
        notifica.setIdDestinatario(destinatario);
        if (notificaService.creaNotifica(notifica) != EsitoInvioNotifica.CREATA) {
            throw new IllegalStateException("Impossibile creare la notifica del messaggio");
        }
        return messaggio;
    }

    @Transactional
    public Messaggio creaMessaggio(
        Integer idRichiesta,
        String testo,
        Authentication authentication
    ) {
        return inviaMessaggio(idRichiesta, testo, authentication);
    }

    private void validaTesto(String testo) {
        if (testo == null || testo.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Il messaggio è obbligatorio");
        }
        if (testo.length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Il messaggio supera 255 caratteri");
        }
    }
}
