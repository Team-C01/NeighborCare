package it.unisa.neighborcare.sottosistemi.gestione_notifiche.controller;

import java.time.LocalDateTime;

import it.unisa.neighborcare.model.entity.TipoNotifica;

public record NotificaDTO(
    Integer idNotifica,
    String titolo,
    String testo,
    TipoNotifica tipoNotifica,
    LocalDateTime dataOra
) {
}
