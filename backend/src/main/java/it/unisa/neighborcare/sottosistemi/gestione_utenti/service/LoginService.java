package it.unisa.neighborcare.sottosistemi.gestione_utenti.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Lazy;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Service;

import it.unisa.neighborcare.model.dao.BeneficiarioDAO;
import it.unisa.neighborcare.model.dao.CoordinatoreDAO;
import it.unisa.neighborcare.model.dao.NeighborDAO;
import it.unisa.neighborcare.model.dao.UtenteRegistratoDAO;
import it.unisa.neighborcare.model.entity.Beneficiario;
import it.unisa.neighborcare.model.entity.Coordinatore;
import it.unisa.neighborcare.model.entity.Neighbor;
import it.unisa.neighborcare.model.entity.StatoNeighbor;
import it.unisa.neighborcare.model.entity.UtenteRegistrato;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.controller.IdentitaDTO;

@Service
public class LoginService implements UserDetailsService {
    private final UtenteRegistratoDAO utenteRegistratoDAO;
    private final NeighborDAO neighborDAO;
    private final CoordinatoreDAO coordinatoreDAO;
    private final BeneficiarioDAO beneficiarioDAO;
    private final AuthenticationManager authenticationManager;
    private final SessionAuthenticationStrategy sessionAuthenticationStrategy;
    private final SecurityContextRepository securityContextRepository;

    public LoginService(
        UtenteRegistratoDAO utenteRegistratoDAO,
        NeighborDAO neighborDAO,
        CoordinatoreDAO coordinatoreDAO,
        BeneficiarioDAO beneficiarioDAO,
        @Lazy AuthenticationManager authenticationManager,
        SessionAuthenticationStrategy sessionAuthenticationStrategy,
        SecurityContextRepository securityContextRepository
    ) {
        this.utenteRegistratoDAO = utenteRegistratoDAO;
        this.neighborDAO = neighborDAO;
        this.coordinatoreDAO = coordinatoreDAO;
        this.beneficiarioDAO = beneficiarioDAO;
        this.authenticationManager = authenticationManager;
        this.sessionAuthenticationStrategy = sessionAuthenticationStrategy;
        this.securityContextRepository = securityContextRepository;
    }

    public IdentitaDTO effettuaLogin(
        String email,
        String password,
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        if (email == null || email.isBlank() || password == null || password.isEmpty()) {
            throw new BadCredentialsException("Credenziali non valide");
        }

        Authentication authentication = authenticationManager.authenticate(
            UsernamePasswordAuthenticationToken.unauthenticated(email, password)
        );
        request.getSession(true);
        sessionAuthenticationStrategy.onAuthentication(authentication, request, response);

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);

        return identitaDa(authentication);
    }

    public void effettuaLogout(
        HttpServletRequest request,
        HttpServletResponse response,
        Authentication authentication
    ) {
        new SecurityContextLogoutHandler().logout(request, response, authentication);
    }

    @Override
    public UtenteAutenticato loadUserByUsername(String email) {
        UtenteRegistrato utente = utenteRegistratoDAO.trovaPerEmail(email)
            .orElseThrow(() -> new UsernameNotFoundException("Utente non trovato"));
        if (utente.getIdUtente() == null
            || utente.getPasswordHash() == null
            || utente.getNome() == null
            || utente.getCognome() == null
            || utente.getEmail() == null) {
            throw new UsernameNotFoundException("Utente non valido");
        }

        List<UtenteAutenticato> identitaTrovate = new ArrayList<>(3);
        Optional<Neighbor> neighbor = neighborDAO.trovaPerIdUtente(utente.getIdUtente());
        neighbor.ifPresent(value -> {
            if (value.getIdComunita() != null && value.getStatoNeighbor() != null) {
                identitaTrovate.add(new UtenteAutenticato(
                    utente.getIdUtente(),
                    utente.getNome(),
                    utente.getCognome(),
                    utente.getEmail(),
                    utente.getPasswordHash(),
                    RuoloUtente.NEIGHBOR,
                    value.getIdComunita(),
                    value.getStatoNeighbor() == StatoNeighbor.VERIFICATO
                ));
            }
        });

        Optional<Coordinatore> coordinatore = coordinatoreDAO.trovaPerIdUtente(utente.getIdUtente());
        coordinatore.ifPresent(value -> {
            if (value.getIdComunita() != null) {
                identitaTrovate.add(new UtenteAutenticato(
                    utente.getIdUtente(),
                    utente.getNome(),
                    utente.getCognome(),
                    utente.getEmail(),
                    utente.getPasswordHash(),
                    RuoloUtente.COORDINATORE,
                    value.getIdComunita(),
                    true
                ));
            }
        });

        Optional<Beneficiario> beneficiario = beneficiarioDAO.trovaPerIdUtente(utente.getIdUtente());
        beneficiario.ifPresent(value -> {
            if (value.getIdComunita() != null) {
                identitaTrovate.add(new UtenteAutenticato(
                    utente.getIdUtente(),
                    utente.getNome(),
                    utente.getCognome(),
                    utente.getEmail(),
                    utente.getPasswordHash(),
                    RuoloUtente.BENEFICIARIO,
                    value.getIdComunita(),
                    true
                ));
            }
        });

        if (identitaTrovate.size() != 1) {
            throw new UsernameNotFoundException("Identità utente non valida");
        }
        return identitaTrovate.getFirst();
    }

    private IdentitaDTO identitaDa(Authentication authentication) {
        if (!(authentication.getPrincipal() instanceof UtenteAutenticato utente)) {
            throw new BadCredentialsException("Identità non valida");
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
