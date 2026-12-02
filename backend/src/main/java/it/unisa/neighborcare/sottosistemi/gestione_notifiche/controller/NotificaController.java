package it.unisa.neighborcare.sottosistemi.gestione_notifiche.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.neighborcare.model.entity.Notifica;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.NotificaService;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.UtenteAutenticato;

@RestController
@RequestMapping("/api/notifiche")
public class NotificaController {
    private final NotificaService notificaService;

    public NotificaController(NotificaService notificaService) {
        this.notificaService = notificaService;
    }

    @GetMapping
    public List<NotificaDTO> notificheUtenteCorrente(Authentication authentication) {
        if (authentication == null
            || !authentication.isAuthenticated()
            || !(authentication.getPrincipal() instanceof UtenteAutenticato utente)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return notificaService.trovaPerDestinatario(utente.getIdUtente()).stream()
            .map(this::converti)
            .toList();
    }

    private NotificaDTO converti(Notifica notifica) {
        return new NotificaDTO(
            notifica.getIdNotifica(),
            notifica.getTitolo(),
            notifica.getTesto(),
            notifica.getTipoNotifica(),
            notifica.getDataOra()
        );
    }
}
