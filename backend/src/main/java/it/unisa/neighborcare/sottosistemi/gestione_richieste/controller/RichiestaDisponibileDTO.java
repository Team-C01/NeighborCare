package it.unisa.neighborcare.sottosistemi.gestione_richieste.controller;

import java.time.LocalDateTime;

import it.unisa.neighborcare.model.entity.Richiesta;

public record RichiestaDisponibileDTO(
    Integer idRichiesta,
    String codiceRichiesta,
    String tipologiaCommissione,
    LocalDateTime dataRitiro,
    LocalDateTime dataConsegna,
    LocalDateTime inizioFasciaRitiro,
    LocalDateTime fineFasciaRitiro,
    LocalDateTime inizioFasciaConsegna,
    LocalDateTime fineFasciaConsegna,
    String stato
) {
    public static RichiestaDisponibileDTO daEntita(Richiesta richiesta) {
        return new RichiestaDisponibileDTO(
            richiesta.getIdRichiesta(),
            richiesta.getCodiceRichiesta(),
            richiesta.getTipologiaCommissione(),
            richiesta.getDataRitiro(),
            richiesta.getDataConsegna(),
            richiesta.getInizioFasciaRitiro(),
            richiesta.getFineFasciaRitiro(),
            richiesta.getInizioFasciaConsegna(),
            richiesta.getFineFasciaConsegna(),
            richiesta.getStato().name()
        );
    }
}
