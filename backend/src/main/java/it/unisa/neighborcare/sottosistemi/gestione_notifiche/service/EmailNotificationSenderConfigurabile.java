package it.unisa.neighborcare.sottosistemi.gestione_notifiche.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import it.unisa.neighborcare.model.entity.Notifica;

@Component
public class EmailNotificationSenderConfigurabile implements EmailNotificationSender {
    private final boolean emailAbilitata;

    public EmailNotificationSenderConfigurabile(
        @Value("${neighborcare.notifiche.email.enabled:false}") boolean emailAbilitata
    ) {
        this.emailAbilitata = emailAbilitata;
    }

    @Override
    public EsitoInvioNotifica invia(Notifica notifica) {
        if (!emailAbilitata) {
            return EsitoInvioNotifica.NON_CONFIGURATA;
        }
        throw new IllegalStateException(
            "Invio e-mail abilitato senza un provider di consegna configurato"
        );
    }
}
