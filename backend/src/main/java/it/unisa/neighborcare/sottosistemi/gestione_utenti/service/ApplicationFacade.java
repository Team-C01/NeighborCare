package it.unisa.neighborcare.sottosistemi.gestione_utenti.service;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import it.unisa.neighborcare.model.entity.Messaggio;
import it.unisa.neighborcare.model.entity.Neighbor;
import it.unisa.neighborcare.sottosistemi.gestione_comunicazione.service.ChatAccesso;
import it.unisa.neighborcare.sottosistemi.gestione_comunicazione.service.ChatService;
import it.unisa.neighborcare.sottosistemi.gestione_comunicazione.service.MessaggioService;
import it.unisa.neighborcare.sottosistemi.gestione_comunita.service.ComunitaService;
import it.unisa.neighborcare.sottosistemi.gestione_neighbor.service.MotivoDisattivazione;
import it.unisa.neighborcare.sottosistemi.gestione_neighbor.service.NeighborService;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.controller.IdentitaDTO;

@Service
public class ApplicationFacade {
    private final LoginService loginService;
    private final NeighborService neighborService;
    private final ComunitaService comunitaService;
    private final ChatService chatService;
    private final MessaggioService messaggioService;

    @Autowired
    public ApplicationFacade(
        LoginService loginService,
        NeighborService neighborService,
        ComunitaService comunitaService,
        ChatService chatService,
        MessaggioService messaggioService
    ) {
        this.loginService = loginService;
        this.neighborService = neighborService;
        this.comunitaService = comunitaService;
        this.chatService = chatService;
        this.messaggioService = messaggioService;
    }

    public ApplicationFacade(
        LoginService loginService,
        NeighborService neighborService,
        ComunitaService comunitaService
    ) {
        this(loginService, neighborService, comunitaService, null, null);
    }

    public IdentitaDTO effettuaLogin(
        String email,
        String password,
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        return loginService.effettuaLogin(email, password, request, response);
    }

    public void effettuaLogout(
        HttpServletRequest request,
        HttpServletResponse response,
        Authentication authentication
    ) {
        loginService.effettuaLogout(request, response, authentication);
    }

    public IdentitaDTO identitaCorrente(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof UtenteAutenticato utente)) {
            throw new IllegalStateException("Identità autenticata non disponibile");
        }
        return new IdentitaDTO(
            utente.getIdUtente(),
            utente.getNome(),
            utente.getCognome(),
            utente.getEmail(),
            utente.getRuolo(),
            utente.getIdComunita()
        );
    }

    public List<Neighbor> ottieniNeighborsInAttesa(Integer idComunita) {
        return comunitaService.ottieniNeighborsInAttesa(idComunita);
    }

    public Neighbor ottieniProfiloNeighborInAttesa(String codiceNeighbor, Integer idComunita) {
        return neighborService.ottieniProfiloInAttesa(codiceNeighbor, idComunita);
    }

    public void attivaNeighbor(String codiceNeighbor, Integer idComunita) {
        neighborService.attivaNeighbor(codiceNeighbor, idComunita);
    }

    public void rifiutaNeighbor(String codiceNeighbor, Integer idComunita) {
        neighborService.rifiutaNeighbor(codiceNeighbor, idComunita);
    }

    public List<Neighbor> ottieniNeighborsVerificati(Integer idComunita) {
        return neighborService.ottieniNeighborsVerificati(idComunita);
    }

    public Neighbor ottieniProfiloNeighborVerificato(String codiceNeighbor, Integer idComunita) {
        return neighborService.ottieniProfiloVerificato(codiceNeighbor, idComunita);
    }

    public void disattivaNeighbor(
        String codiceNeighbor,
        Integer idComunita,
        MotivoDisattivazione motivo,
        String note
    ) {
        neighborService.disattivaNeighbor(codiceNeighbor, idComunita, motivo, note);
    }

    public ChatAccesso ottieniChat(Integer idRichiesta, Authentication authentication) {
        return chatService.ottieniChat(idRichiesta, authentication);
    }

    public void creaChat(Integer idRichiesta, Authentication authentication) {
        chatService.creaChat(idRichiesta, authentication);
    }

    public List<Messaggio> ottieniMessaggi(ChatAccesso accesso) {
        return chatService.ottieniMessaggi(accesso);
    }

    public List<Messaggio> ottieniMessaggi(Integer idRichiesta, Authentication authentication) {
        return chatService.ottieniMessaggi(idRichiesta, authentication);
    }

    public Messaggio inviaMessaggio(
        Integer idRichiesta,
        String testo,
        Authentication authentication
    ) {
        return messaggioService.inviaMessaggio(idRichiesta, testo, authentication);
    }

    public Messaggio creaMessaggio(
        Integer idRichiesta,
        String testo,
        Authentication authentication
    ) {
        return messaggioService.creaMessaggio(idRichiesta, testo, authentication);
    }
}
