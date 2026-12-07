package it.unisa.neighborcare.sottosistemi.gestione_utenti.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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

import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.LoginService;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.RegistrazioneService;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.ApplicationFacade;

@RestController
@RequestMapping("/api/auth")
public class AutenticazioneController {
    private final ApplicationFacade applicationFacade;
    private final RegistrazioneService registrazioneService;
    private final LoginService loginService;

    public AutenticazioneController(
        ApplicationFacade applicationFacade,
        RegistrazioneService registrazioneService,
        LoginService loginService
    ) {
        this.applicationFacade = applicationFacade;
        this.registrazioneService = registrazioneService;
        this.loginService = loginService;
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

    @PostMapping(path = "/registrazione", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<IdentitaDTO> registrazione(
        @RequestBody RegistrazioneBeneficiarioDTO dati,
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        var beneficiario = registrazioneService.registra(dati);
        IdentitaDTO identita = loginService.effettuaLogin(
            beneficiario.getEmail(),
            dati.password(),
            request,
            response
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(identita);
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
