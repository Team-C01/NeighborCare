package it.unisa.neighborcare.sottosistemi.gestione_utenti.service;

import java.util.Objects;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import it.unisa.neighborcare.model.dao.NeighborDAO;
import it.unisa.neighborcare.model.dao.RichiestaDAO;
import it.unisa.neighborcare.model.entity.Richiesta;
import it.unisa.neighborcare.model.entity.StatoNeighbor;

@Service
public class AutorizzazioneService {
    private final RichiestaDAO richiestaDAO;
    private final NeighborDAO neighborDAO;

    public AutorizzazioneService(RichiestaDAO richiestaDAO, NeighborDAO neighborDAO) {
        this.richiestaDAO = richiestaDAO;
        this.neighborDAO = neighborDAO;
    }

    public boolean beneficiarioTitolareRichiesta(Integer idRichiesta, Authentication authentication) {
        UtenteAutenticato utente = utenteAutenticato(authentication);
        if (utente == null || !RuoloUtente.BENEFICIARIO.equals(utente.getRuolo())) {
            return false;
        }
        return richiestaDAO.trovaPerId(idRichiesta)
            .map(richiesta -> Objects.equals(richiesta.getIdBeneficiario(), utente.getIdUtente())
                && Objects.equals(richiesta.getIdComunita(), utente.getIdComunita()))
            .orElse(false);
    }

    public boolean partecipanteRichiesta(Integer idRichiesta, Authentication authentication) {
        UtenteAutenticato utente = utenteAutenticato(authentication);
        if (utente == null) {
            return false;
        }
        return richiestaDAO.trovaPerId(idRichiesta)
            .map(richiesta -> ePartecipante(utente, richiesta))
            .orElse(false);
    }

    public boolean neighborDellaComunita(Integer idComunita, Authentication authentication) {
        UtenteAutenticato utente = utenteAutenticato(authentication);
        if (utente == null || !RuoloUtente.NEIGHBOR.equals(utente.getRuolo())
            || !Objects.equals(utente.getIdComunita(), idComunita)) {
            return false;
        }
        return neighborAttivo(utente);
    }

    public boolean coordinatoreDellaComunita(Integer idComunita, Authentication authentication) {
        UtenteAutenticato utente = utenteAutenticato(authentication);
        return utente != null
            && RuoloUtente.COORDINATORE.equals(utente.getRuolo())
            && Objects.equals(utente.getIdComunita(), idComunita);
    }

    private boolean ePartecipante(UtenteAutenticato utente, Richiesta richiesta) {
        if (!Objects.equals(richiesta.getIdComunita(), utente.getIdComunita())) {
            return false;
        }
        if (RuoloUtente.BENEFICIARIO.equals(utente.getRuolo())) {
            return Objects.equals(richiesta.getIdBeneficiario(), utente.getIdUtente());
        }
        return RuoloUtente.NEIGHBOR.equals(utente.getRuolo())
            && Objects.equals(richiesta.getIdNeighbor(), utente.getIdUtente())
            && neighborAttivo(utente);
    }

    private boolean neighborAttivo(UtenteAutenticato utente) {
        return neighborDAO.trovaPerIdUtente(utente.getIdUtente())
            .map(neighbor -> neighbor.getStatoNeighbor() == StatoNeighbor.VERIFICATO
                && Objects.equals(neighbor.getIdComunita(), utente.getIdComunita()))
            .orElse(false);
    }

    private UtenteAutenticato utenteAutenticato(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
            || !(authentication.getPrincipal() instanceof UtenteAutenticato utente)) {
            return null;
        }
        return utente;
    }
}
