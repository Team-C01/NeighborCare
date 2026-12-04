package it.unisa.neighborcare.sottosistemi.gestione_notifiche.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import it.unisa.neighborcare.model.dao.NotificaDAO;
import it.unisa.neighborcare.model.entity.Notifica;
import it.unisa.neighborcare.model.entity.TipoNotifica;

@Service
public class NotificaService {
    private static final Logger LOGGER = LoggerFactory.getLogger(NotificaService.class);

    private final NotificaDAO notificaDAO;
    private final EmailNotificationSender emailNotificationSender;

    public NotificaService(
        NotificaDAO notificaDAO,
        EmailNotificationSender emailNotificationSender
    ) {
        this.notificaDAO = notificaDAO;
        this.emailNotificationSender = emailNotificationSender;
    }

    public EsitoInvioNotifica creaNotifica(Notifica notifica) {
        valida(notifica);
        if (!StringUtils.hasText(notifica.getCodiceNotifica())) {
            notifica.setCodiceNotifica(UUID.randomUUID().toString());
        }
        if (notifica.getDataOra() == null) {
            notifica.setDataOra(LocalDateTime.now());
        }

        try {
            notificaDAO.inserisci(notifica);
            return EsitoInvioNotifica.CREATA;
        } catch (DuplicateKeyException exception) {
            return EsitoInvioNotifica.GIA_PRESENTE;
        }
    }

    public EsitoInvioNotifica inviaNotifica(Notifica notifica) {
        EsitoInvioNotifica esitoCreazione = creaNotifica(notifica);
        if (esitoCreazione != EsitoInvioNotifica.CREATA) {
            return esitoCreazione;
        }
        return inviaEmailDopoCommit(notifica);
    }

    public EsitoInvioNotifica inviaEmailDopoCommit(Notifica notifica) {
        if (notifica.getTipoNotifica() != TipoNotifica.DISATTIVAZIONE_CONFERMATA) {
            return EsitoInvioNotifica.NON_RICHIESTA;
        }

        try {
            EsitoInvioNotifica esito = emailNotificationSender.invia(notifica);
            if (esito == EsitoInvioNotifica.NON_CONFIGURATA || esito == EsitoInvioNotifica.FALLITA) {
                LOGGER.warn(
                    "Invio e-mail della notifica {} terminato con esito {}",
                    notifica.getCodiceNotifica(),
                    esito
                );
            }
            return esito;
        } catch (RuntimeException exception) {
            LOGGER.warn("Invio e-mail della notifica {} non riuscito", notifica.getCodiceNotifica(), exception);
            return EsitoInvioNotifica.FALLITA;
        }
    }

    public List<Notifica> trovaPerDestinatario(Integer idDestinatario) {
        if (idDestinatario == null || idDestinatario <= 0) {
            throw new IllegalArgumentException("Id destinatario non valido");
        }
        return List.copyOf(notificaDAO.trovaPerDestinatario(idDestinatario));
    }

    private void valida(Notifica notifica) {
        if (notifica == null
            || !StringUtils.hasText(notifica.getTitolo())
            || notifica.getTitolo().length() > 200
            || !StringUtils.hasText(notifica.getTesto())
            || notifica.getTesto().length() > 2000
            || (StringUtils.hasText(notifica.getCodiceNotifica())
                && notifica.getCodiceNotifica().length() > 100)
            || notifica.getTipoNotifica() == null
            || notifica.getIdDestinatario() == null
            || notifica.getIdDestinatario() <= 0) {
            throw new IllegalArgumentException("Dati della notifica non validi");
        }
    }
}
