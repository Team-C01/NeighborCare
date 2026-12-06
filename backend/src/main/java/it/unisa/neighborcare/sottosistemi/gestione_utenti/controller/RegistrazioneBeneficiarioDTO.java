package it.unisa.neighborcare.sottosistemi.gestione_utenti.controller;

import java.time.LocalDate;

public record RegistrazioneBeneficiarioDTO(
    String nome,
    String cognome,
    LocalDate dataNascita,
    String indirizzo,
    String email,
    String password,
    Integer idComunita
) {
}
