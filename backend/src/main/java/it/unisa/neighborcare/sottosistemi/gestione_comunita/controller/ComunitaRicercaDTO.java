package it.unisa.neighborcare.sottosistemi.gestione_comunita.controller;

import it.unisa.neighborcare.model.entity.ComunitaConCoordinatore;

public record ComunitaRicercaDTO(
    Integer idComunita,
    String nome,
    String nomeCoordinatore,
    String cognomeCoordinatore
) {
    public static ComunitaRicercaDTO daEntita(ComunitaConCoordinatore comunita) {
        return new ComunitaRicercaDTO(
            comunita.idComunita(),
            comunita.nome(),
            comunita.nomeCoordinatore(),
            comunita.cognomeCoordinatore()
        );
    }
}
