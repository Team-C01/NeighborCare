package it.unisa.neighborcare.sottosistemi.gestione_richieste.controller;

public record RisultatoCreazioneRichiestaDTO(
    String codiceRichiesta,
    String stato,
    String messaggio
) {}
