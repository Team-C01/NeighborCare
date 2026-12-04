package it.unisa.neighborcare.sottosistemi.gestione_comunicazione.controller;

import java.time.LocalDateTime;

import it.unisa.neighborcare.model.entity.Messaggio;

public record MessaggioDTO(
    Integer idMessaggio,
    String testo,
    LocalDateTime dataOra,
    boolean mio
) {
    public static MessaggioDTO daEntita(Messaggio messaggio, Integer idUtenteCorrente) {
        return new MessaggioDTO(
            messaggio.getIdMessaggio(),
            messaggio.getTesto(),
            messaggio.getDataOra(),
            idUtenteCorrente.equals(messaggio.getIdMittente())
        );
    }
}
