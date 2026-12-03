package it.unisa.neighborcare.sottosistemi.gestione_richieste.controller;

import it.unisa.neighborcare.model.entity.Richiesta;

public record RichiestaDTO(
    Integer idRichiesta,
    String codiceRichiesta,
    String tipologiaCommissione,
    String descrizione,
    String luogoRitiro,
    String luogoConsegna,
    String stato
) {
    public static RichiestaDTO daEntita(Richiesta richiesta) {
        return new RichiestaDTO(
            richiesta.getIdRichiesta(),
            richiesta.getCodiceRichiesta(),
            richiesta.getTipologiaCommissione(),
            richiesta.getDescrizione(),
            richiesta.getLuogoRitiro(),
            richiesta.getLuogoConsegna(),
            richiesta.getStato().name()
        );
    }
}
