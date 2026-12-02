package it.unisa.neighborcare.sottosistemi.gestione_utenti.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import it.unisa.neighborcare.sottosistemi.gestione_utenti.controller.IdentitaDTO;

@Service
public class ApplicationFacade {
    private final LoginService loginService;

    public ApplicationFacade(LoginService loginService) {
        this.loginService = loginService;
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
}
