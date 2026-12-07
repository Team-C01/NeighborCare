package it.unisa.neighborcare.sottosistemi.gestione_richieste.controller;

import it.unisa.neighborcare.model.entity.Richiesta;

public record RichiestaDTO(
    Integer idRichiesta,
    String codiceRichiesta,
    String tipologiaCommissione,
    String descrizione,
    String luogoRitiro,
    String luogoConsegna,
    String nomeNeighbor,
    String cognomeNeighbor,
    String stato
) {
    public static RichiestaDTO daEntita(Richiesta richiesta, String nomeNeighbor, String cognomeNeighbor) {
        return new RichiestaDTO(
            richiesta.getIdRichiesta(),
            richiesta.getCodiceRichiesta(),
            richiesta.getTipologiaCommissione(),
            richiesta.getDescrizione(),
            richiesta.getLuogoRitiro(),
            richiesta.getLuogoConsegna(),
            nomeNeighbor,
            cognomeNeighbor,
            richiesta.getStato().name()
        );
    }
}
