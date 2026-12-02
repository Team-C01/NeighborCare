package it.unisa.neighborcare.sottosistemi.gestione_utenti.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.ApplicationFacade;

@RestController
@RequestMapping("/api/auth")
public class AutenticazioneController {
    private final ApplicationFacade applicationFacade;

    public AutenticazioneController(ApplicationFacade applicationFacade) {
        this.applicationFacade = applicationFacade;
    }

    @PostMapping("/login")
    public IdentitaDTO login(
        @RequestBody CredenzialiLoginDTO credenziali,
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        if (credenziali == null) {
            throw new BadCredentialsException("Credenziali non valide");
        }
        return applicationFacade.effettuaLogin(
            credenziali.email(),
            credenziali.password(),
            request,
            response
        );
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
        HttpServletRequest request,
        HttpServletResponse response,
        Authentication authentication
    ) {
        applicationFacade.effettuaLogout(request, response, authentication);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public IdentitaDTO identitaCorrente(Authentication authentication) {
        return applicationFacade.identitaCorrente(authentication);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Void> credenzialiNonValide() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }
}
