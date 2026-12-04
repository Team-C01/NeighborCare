package it.unisa.neighborcare.sottosistemi.gestione_comunicazione.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.neighborcare.model.entity.Messaggio;
import it.unisa.neighborcare.sottosistemi.gestione_comunicazione.service.ChatAccesso;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.ApplicationFacade;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.UtenteAutenticato;

@RestController
@RequestMapping("/api/richieste/{idRichiesta}/chat")
public class ChatController {
    private final ApplicationFacade applicationFacade;

    public ChatController(ApplicationFacade applicationFacade) {
        this.applicationFacade = applicationFacade;
    }

    @GetMapping
    public ChatDTO ottieniChat(
        @PathVariable Integer idRichiesta,
        Authentication authentication
    ) {
        ChatAccesso accesso = applicationFacade.ottieniChat(idRichiesta, authentication);
        List<MessaggioDTO> messaggi = applicationFacade.ottieniMessaggi(accesso).stream()
            .map(messaggio -> MessaggioDTO.daEntita(messaggio, idUtenteCorrente(authentication)))
            .toList();
        return ChatDTO.daAccesso(accesso, messaggi);
    }

    @PostMapping
    public ChatDTO creaChat(
        @PathVariable Integer idRichiesta,
        Authentication authentication
    ) {
        applicationFacade.creaChat(idRichiesta, authentication);
        return ottieniChat(idRichiesta, authentication);
    }

    @GetMapping("/messaggi")
    public List<MessaggioDTO> ottieniMessaggi(
        @PathVariable Integer idRichiesta,
        Authentication authentication
    ) {
        return applicationFacade.ottieniMessaggi(idRichiesta, authentication).stream()
            .map(messaggio -> MessaggioDTO.daEntita(messaggio, idUtenteCorrente(authentication)))
            .toList();
    }

    @PostMapping("/messaggi")
    public MessaggioDTO inviaMessaggio(
        @PathVariable Integer idRichiesta,
        @RequestBody InviaMessaggioDTO richiesta,
        Authentication authentication
    ) {
        if (richiesta == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Messaggio obbligatorio");
        }
        Messaggio messaggio = applicationFacade.inviaMessaggio(
            idRichiesta,
            richiesta.testo(),
            authentication
        );
        return MessaggioDTO.daEntita(messaggio, idUtenteCorrente(authentication));
    }

    private Integer idUtenteCorrente(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
            || !(authentication.getPrincipal() instanceof UtenteAutenticato utente)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return utente.getIdUtente();
    }
}
