package it.unisa.neighborcare.sottosistemi.gestione_richieste.controller;

import it.unisa.neighborcare.model.entity.Richiesta;

public record RichiestaChatDTO(
    Integer idRichiesta,
    String codiceRichiesta,
    String stato
) {
    public static RichiestaChatDTO daEntita(Richiesta richiesta) {
        return new RichiestaChatDTO(
            richiesta.getIdRichiesta(),
            richiesta.getCodiceRichiesta(),
            richiesta.getStato().name()
        );
    }
}
