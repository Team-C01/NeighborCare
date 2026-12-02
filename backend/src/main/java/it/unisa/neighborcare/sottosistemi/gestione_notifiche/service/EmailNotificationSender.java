package it.unisa.neighborcare.sottosistemi.gestione_notifiche.service;

import it.unisa.neighborcare.model.entity.Notifica;

public interface EmailNotificationSender {
    EsitoInvioNotifica invia(Notifica notifica);
}
