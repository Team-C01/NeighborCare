package it.unisa.neighborcare.sottosistemi.gestione_neighbor.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.neighborcare.model.entity.Neighbor;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.ApplicationFacade;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.RuoloUtente;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.UtenteAutenticato;

@RestController
@RequestMapping("/api/coordinatore/neighbors")
@PreAuthorize("hasRole('COORDINATORE')")
public class NeighborController {
    private final ApplicationFacade applicationFacade;

    public NeighborController(ApplicationFacade applicationFacade) {
        this.applicationFacade = applicationFacade;
    }

    @GetMapping("/in-attesa")
    public List<NeighborInAttesaDTO> ottieniNeighborsInAttesa(Authentication authentication) {
        Integer idComunita = coordinatoreAutenticato(authentication).getIdComunita();
        return applicationFacade.ottieniNeighborsInAttesa(idComunita).stream()
            .map(neighbor -> new NeighborInAttesaDTO(
                neighbor.getCodiceNeighbor(),
                neighbor.getNome(),
                neighbor.getCognome()
            ))
            .toList();
    }

    @GetMapping("/verificati")
    public List<NeighborVerificatoDTO> ottieniNeighborsVerificati(Authentication authentication) {
        Integer idComunita = coordinatoreAutenticato(authentication).getIdComunita();
        return applicationFacade.ottieniNeighborsVerificati(idComunita).stream()
            .map(neighbor -> new NeighborVerificatoDTO(
                neighbor.getCodiceNeighbor(),
                neighbor.getNome(),
                neighbor.getCognome()
            ))
            .toList();
    }

    @GetMapping("/verificati/{codiceNeighbor}")
    public ProfiloNeighborVerificatoDTO ottieniProfiloVerificato(
        @PathVariable String codiceNeighbor,
        Authentication authentication
    ) {
        Neighbor neighbor = applicationFacade.ottieniProfiloNeighborVerificato(
            codiceNeighbor,
            coordinatoreAutenticato(authentication).getIdComunita()
        );
        return new ProfiloNeighborVerificatoDTO(
            neighbor.getCodiceNeighbor(),
            neighbor.getNome(),
            neighbor.getCognome()
        );
    }

    @GetMapping("/{codiceNeighbor}")
    public ProfiloNeighborDTO ottieniProfilo(
        @PathVariable String codiceNeighbor,
        Authentication authentication
    ) {
        Neighbor neighbor = applicationFacade.ottieniProfiloNeighborInAttesa(
            codiceNeighbor,
            coordinatoreAutenticato(authentication).getIdComunita()
        );
        return new ProfiloNeighborDTO(
            neighbor.getCodiceNeighbor(),
            neighbor.getNome(),
            neighbor.getCognome(),
            neighbor.getDataNascita(),
            neighbor.getIndirizzo(),
            neighbor.getEmail(),
            neighbor.getTipoDocumento(),
            neighbor.getCodiceDocumento(),
            neighbor.getImmagineDocumento()
        );
    }

    @PostMapping("/{codiceNeighbor}/verifica")
    public ResponseEntity<Void> attivaNeighbor(
        @PathVariable String codiceNeighbor,
        Authentication authentication
    ) {
        applicationFacade.attivaNeighbor(
            codiceNeighbor,
            coordinatoreAutenticato(authentication).getIdComunita()
        );
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{codiceNeighbor}/rifiuta")
    public ResponseEntity<Void> rifiutaNeighbor(
        @PathVariable String codiceNeighbor,
        Authentication authentication
    ) {
        applicationFacade.rifiutaNeighbor(
            codiceNeighbor,
            coordinatoreAutenticato(authentication).getIdComunita()
        );
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{codiceNeighbor}/disattivazione")
    public ResponseEntity<Void> disattivaNeighbor(
        @PathVariable String codiceNeighbor,
        @RequestBody DisattivazioneNeighborRequestDTO richiesta,
        Authentication authentication
    ) {
        UtenteAutenticato coordinatore = coordinatoreAutenticato(authentication);
        applicationFacade.disattivaNeighbor(
            codiceNeighbor,
            coordinatore.getIdComunita(),
            richiesta == null ? null : richiesta.motivoDisattivazione(),
            richiesta == null ? null : richiesta.note()
        );
        return ResponseEntity.noContent().build();
    }

    private UtenteAutenticato coordinatoreAutenticato(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (!(authentication.getPrincipal() instanceof UtenteAutenticato utente)
            || !RuoloUtente.COORDINATORE.equals(utente.getRuolo())
            || authentication.getAuthorities().stream()
                .noneMatch(authority -> "ROLE_COORDINATORE".equals(authority.getAuthority()))
            || utente.getIdComunita() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return utente;
    }
}
