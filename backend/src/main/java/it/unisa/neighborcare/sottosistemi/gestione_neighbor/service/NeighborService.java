package it.unisa.neighborcare.sottosistemi.gestione_neighbor.service;

import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.neighborcare.model.dao.NeighborDAO;
import it.unisa.neighborcare.model.entity.Neighbor;
import it.unisa.neighborcare.model.entity.Notifica;
import it.unisa.neighborcare.model.entity.StatoNeighbor;
import it.unisa.neighborcare.model.entity.TipoNotifica;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.EsitoInvioNotifica;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.NotificaService;

@Service
public class NeighborService {
    private final NeighborDAO neighborDAO;
    private final NotificaService notificaService;

    public NeighborService(NeighborDAO neighborDAO, NotificaService notificaService) {
        this.neighborDAO = neighborDAO;
        this.notificaService = notificaService;
    }

    @Transactional(readOnly = true)
    public Neighbor ottieniProfiloInAttesa(String codiceNeighbor, Integer idComunita) {
        validaRichiesta(codiceNeighbor, idComunita);
        return neighborDAO.trovaInAttesaPerCodiceEComunita(codiceNeighbor, idComunita)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Neighbor in attesa non trovato"
            ));
    }

    @Transactional
    public void attivaNeighbor(String codiceNeighbor, Integer idComunita) {
        Neighbor neighbor = ottieniNeighborPerTransizione(codiceNeighbor, idComunita);
        if (!neighbor.verifica()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Neighbor non più in attesa di verifica");
        }
        aggiornaStatoEInviaNotifica(
            neighbor,
            idComunita,
            StatoNeighbor.VERIFICATO,
            TipoNotifica.VERIFICA_CONFERMATA,
            "Verifica confermata",
            "La verifica del tuo profilo Neighbor è stata confermata."
        );
    }

    @Transactional
    public void rifiutaNeighbor(String codiceNeighbor, Integer idComunita) {
        Neighbor neighbor = ottieniNeighborPerTransizione(codiceNeighbor, idComunita);
        if (!neighbor.rifiuta()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Neighbor non più in attesa di verifica");
        }
        aggiornaStatoEInviaNotifica(
            neighbor,
            idComunita,
            StatoNeighbor.RIFIUTATO,
            TipoNotifica.NEIGHBOR_RIFIUTATO,
            "Neighbor rifiutato",
            "La verifica del tuo profilo Neighbor non è stata approvata."
        );
    }

    private Neighbor ottieniNeighborPerTransizione(String codiceNeighbor, Integer idComunita) {
        validaRichiesta(codiceNeighbor, idComunita);
        return neighborDAO.trovaInAttesaPerCodiceEComunita(codiceNeighbor, idComunita)
            .orElseGet(() -> {
                Neighbor neighbor = neighborDAO.trovaPerCodice(codiceNeighbor)
                    .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Neighbor non trovato"
                    ));
                if (!Objects.equals(idComunita, neighbor.getIdComunita())) {
                    throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Neighbor non trovato");
                }
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Neighbor non più in attesa di verifica"
                );
            });
    }

    private void aggiornaStatoEInviaNotifica(
        Neighbor neighbor,
        Integer idComunita,
        StatoNeighbor stato,
        TipoNotifica tipoNotifica,
        String titolo,
        String testo
    ) {
        if (neighbor.getIdUtente() == null
            || !neighborDAO.aggiornaStatoInAttesa(neighbor.getCodiceNeighbor(), idComunita, stato)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Impossibile aggiornare lo stato del Neighbor");
        }

        Notifica notifica = new Notifica();
        notifica.setTitolo(titolo);
        notifica.setTesto(testo);
        notifica.setTipoNotifica(tipoNotifica);
        notifica.setIdDestinatario(neighbor.getIdUtente());
        if (notificaService.creaNotifica(notifica) != EsitoInvioNotifica.CREATA) {
            throw new IllegalStateException("Impossibile creare la notifica per il Neighbor");
        }
    }

    private void validaRichiesta(String codiceNeighbor, Integer idComunita) {
        if (!StringUtils.hasText(codiceNeighbor)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Codice Neighbor non valido");
        }
        if (idComunita == null || idComunita <= 0) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }
}
