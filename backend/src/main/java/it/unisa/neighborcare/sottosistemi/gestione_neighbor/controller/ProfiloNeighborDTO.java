package it.unisa.neighborcare.sottosistemi.gestione_neighbor.controller;

import java.time.LocalDate;

public record ProfiloNeighborDTO(
    String codiceNeighbor,
    String nome,
    String cognome,
    LocalDate dataNascita,
    String indirizzo,
    String email,
    String tipoDocumento,
    String codiceDocumento,
    byte[] immagineDocumento
) {
}
