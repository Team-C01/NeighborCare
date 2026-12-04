package it.unisa.neighborcare.sottosistemi.gestione_neighbor.service;

import java.util.List;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.neighborcare.model.dao.NeighborDAO;
import it.unisa.neighborcare.model.dao.RichiestaDAO;
import it.unisa.neighborcare.model.entity.Neighbor;
import it.unisa.neighborcare.model.entity.Notifica;
import it.unisa.neighborcare.model.entity.StatoNeighbor;
import it.unisa.neighborcare.model.entity.TipoNotifica;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.EsitoInvioNotifica;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.NotificaService;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.service.CampoObbligatorioStrategy;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.service.ValidatoreCampo;

@Service
public class NeighborService {
    private final ValidatoreCampo validatoreMotivo = creaValidatoreMotivo();
    private final NeighborDAO neighborDAO;
    private final RichiestaDAO richiestaDAO;
    private final NotificaService notificaService;

    public NeighborService(
        NeighborDAO neighborDAO,
        RichiestaDAO richiestaDAO,
        NotificaService notificaService
    ) {
        this.neighborDAO = neighborDAO;
        this.richiestaDAO = richiestaDAO;
        this.notificaService = notificaService;
    }

    @Transactional(readOnly = true)
    public List<Neighbor> ottieniNeighborsVerificati(Integer idComunita) {
        validaComunita(idComunita);
        return List.copyOf(neighborDAO.trovaVerificatiPerComunita(idComunita));
    }

    @Transactional(readOnly = true)
    public Neighbor ottieniProfiloVerificato(String codiceNeighbor, Integer idComunita) {
        validaRichiesta(codiceNeighbor, idComunita);
        return neighborDAO.trovaVerificatoPerCodiceEComunita(codiceNeighbor, idComunita)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Neighbor verificato non trovato"
            ));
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

    @Transactional
    public void disattivaNeighbor(
        String codiceNeighbor,
        Integer idComunita,
        MotivoDisattivazione motivo,
        String note
    ) {
        validaRichiesta(codiceNeighbor, idComunita);
        validaMotivazione(motivo, note);

        Neighbor selezionato = neighborDAO.trovaPerCodice(codiceNeighbor)
            .filter(neighbor -> Objects.equals(idComunita, neighbor.getIdComunita()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Neighbor non trovato"));
        if (selezionato.getIdUtente() == null) {
            throw new IllegalStateException("Id utente Neighbor non disponibile");
        }
        Neighbor neighbor = neighborDAO.trovaPerIdUtenteConLock(selezionato.getIdUtente())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Neighbor non trovato"));
        if (!Objects.equals(idComunita, neighbor.getIdComunita())
            || !Objects.equals(codiceNeighbor, neighbor.getCodiceNeighbor())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Neighbor non trovato");
        }

        if (neighbor.getStatoNeighbor() != StatoNeighbor.VERIFICATO) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Il Neighbor non è più verificato"
            );
        }
        if (richiestaDAO.haRichiesteInCarico(neighbor.getIdUtente())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Il Neighbor ha richieste in carico"
            );
        }

        String motivazione = motivo.getDescrizione();
        String noteNormalizzate = StringUtils.hasText(note) ? note.trim() : null;
        if (noteNormalizzate != null) {
            motivazione += " - " + noteNormalizzate;
        }
        if (!neighborDAO.disattiva(codiceNeighbor, motivazione)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Impossibile aggiornare lo stato del Neighbor"
            );
        }

        Notifica notifica = new Notifica();
        notifica.setTitolo("Disattivazione Confermata");
        notifica.setTesto("Il tuo account Neighbor è stato disattivato. Motivazione: " + motivazione);
        notifica.setTipoNotifica(TipoNotifica.DISATTIVAZIONE_CONFERMATA);
        notifica.setIdDestinatario(neighbor.getIdUtente());
        if (notificaService.creaNotifica(notifica) != EsitoInvioNotifica.CREATA) {
            throw new IllegalStateException("Impossibile creare la notifica di disattivazione");
        }

        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException("Transazione non disponibile per l'invio della notifica");
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                notificaService.inviaEmailDopoCommit(notifica);
            }
        });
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
        validaComunita(idComunita);
    }

    private void validaComunita(Integer idComunita) {
        if (idComunita == null || idComunita <= 0) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private void validaMotivazione(MotivoDisattivazione motivo, String note) {
        if (motivo == null || !validatoreMotivo.eseguiValidazione(motivo.getDescrizione())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Motivo di disattivazione obbligatorio");
        }
        if (note != null && note.length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le note non possono superare 255 caratteri");
        }
    }

    private static ValidatoreCampo creaValidatoreMotivo() {
        ValidatoreCampo validatore = new ValidatoreCampo();
        validatore.setStrategia(new CampoObbligatorioStrategy());
        return validatore;
    }
}
