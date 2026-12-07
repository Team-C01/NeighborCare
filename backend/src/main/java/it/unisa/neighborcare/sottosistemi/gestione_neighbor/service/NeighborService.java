package it.unisa.neighborcare.sottosistemi.gestione_neighbor.service;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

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
import it.unisa.neighborcare.sottosistemi.gestione_utenti.controller.RegistrazioneBeneficiarioDTO;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.RegistrazioneService;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.EsitoInvioNotifica;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.NotificaService;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.service.CampoObbligatorioStrategy;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.service.ValidatoreCampo;

@Service
public class NeighborService {
    private static final Pattern CODICE_DOCUMENTO_ELETTRONICA = Pattern.compile("^[A-Z]{2}\\d{5}[A-Z]{2}$");
    private static final Pattern CODICE_DOCUMENTO_CARTACEA = Pattern.compile("^([A-Z]{2}\\d{7}|\\d{7}[A-Z]{2})$");
    private static final Pattern CODICE_DOCUMENTO_PATENTE = Pattern.compile("^[A-Z]{2}\\d{7}[A-Z]$");
    private static final String DOCUMENTO_ELETTRONICA = "Carta d'Identità Elettronica";
    private static final String DOCUMENTO_CARTACEA = "Carta d'Identità Cartacea";
    private static final String DOCUMENTO_PATENTE = "Patente di Guida";
    private final ValidatoreCampo validatoreMotivo = creaValidatoreMotivo();
    private final NeighborDAO neighborDAO;
    private final RichiestaDAO richiestaDAO;
    private final NotificaService notificaService;
    private final RegistrazioneService registrazioneService;

    public NeighborService(
        NeighborDAO neighborDAO,
        RichiestaDAO richiestaDAO,
        NotificaService notificaService,
        RegistrazioneService registrazioneService
    ) {
        this.neighborDAO = neighborDAO;
        this.richiestaDAO = richiestaDAO;
        this.notificaService = notificaService;
        this.registrazioneService = registrazioneService;
    }

    @Transactional
    public Neighbor registra(
        RegistrazioneBeneficiarioDTO datiUtente,
        String tipoDocumento,
        String codiceDocumento,
        byte[] immagineDocumento
    ) {
        validaDocumento(tipoDocumento, codiceDocumento, immagineDocumento);
        var utente = registrazioneService.creaUtenteRegistrato(datiUtente);

        Neighbor neighbor = new Neighbor();
        neighbor.setIdUtente(utente.getIdUtente());
        neighbor.setNome(utente.getNome());
        neighbor.setCognome(utente.getCognome());
        neighbor.setDataNascita(utente.getDataNascita());
        neighbor.setIndirizzo(utente.getIndirizzo());
        neighbor.setEmail(utente.getEmail());
        neighbor.setPasswordHash(utente.getPasswordHash());
        neighbor.setIdComunita(datiUtente.idComunita());
        neighbor.setCodiceNeighbor(String.format(Locale.ROOT, "NB%04d", utente.getIdUtente()));
        neighbor.setStatoNeighbor(StatoNeighbor.IN_ATTESA_DI_VERIFICA);
        neighbor.setTipoDocumento(tipoDocumento);
        neighbor.setCodiceDocumento(codiceDocumento);
        neighbor.setImmagineDocumento(immagineDocumento);
        neighborDAO.inserisciConUtenteEsistente(neighbor);
        return neighbor;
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

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    notificaService.inviaEmailDopoCommit(notifica);
                }
            });
        } else {
            notificaService.inviaEmailDopoCommit(notifica);
        }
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

    private void validaDocumento(String tipoDocumento, String codiceDocumento, byte[] immagineDocumento) {
        Pattern formato = switch (tipoDocumento == null ? "" : tipoDocumento) {
            case DOCUMENTO_ELETTRONICA -> CODICE_DOCUMENTO_ELETTRONICA;
            case DOCUMENTO_CARTACEA -> CODICE_DOCUMENTO_CARTACEA;
            case DOCUMENTO_PATENTE -> CODICE_DOCUMENTO_PATENTE;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipo documento non valido");
        };
        if (codiceDocumento == null || !formato.matcher(codiceDocumento).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Codice documento non valido");
        }
        if (immagineDocumento == null
            || immagineDocumento.length < 10
            || immagineDocumento.length > 5 * 1024 * 1024
            || !pdfValido(immagineDocumento)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Caricare un solo documento PDF valido fino a 5 MB");
        }
    }

    private boolean pdfValido(byte[] contenuto) {
        byte[] intestazione = "%PDF-".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        for (int indice = 0; indice < intestazione.length; indice++) {
            if (contenuto[indice] != intestazione[indice]) {
                return false;
            }
        }
        byte[] fineDocumento = "%%EOF".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        int inizioRicerca = Math.max(intestazione.length, contenuto.length - 1024);
        for (int indice = inizioRicerca; indice <= contenuto.length - fineDocumento.length; indice++) {
            boolean corrisponde = true;
            for (int posizione = 0; posizione < fineDocumento.length; posizione++) {
                if (contenuto[indice + posizione] != fineDocumento[posizione]) {
                    corrisponde = false;
                    break;
                }
            }
            if (corrisponde) {
                return true;
            }
        }
        return false;
    }

    private static ValidatoreCampo creaValidatoreMotivo() {
        ValidatoreCampo validatore = new ValidatoreCampo();
        validatore.setStrategia(new CampoObbligatorioStrategy());
        return validatore;
    }
}
