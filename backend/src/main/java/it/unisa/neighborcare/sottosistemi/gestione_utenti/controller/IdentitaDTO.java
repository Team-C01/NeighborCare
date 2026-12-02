package it.unisa.neighborcare.sottosistemi.gestione_utenti.controller;

public record IdentitaDTO(
    Integer idUtente,
    String nome,
    String cognome,
    String email,
    String ruolo,
    Integer idComunita
) {
}
