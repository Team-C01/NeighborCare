package it.unisa.neighborcare.sottosistemi.gestione_richieste.service;

public class LimiteRichiesteRaggiuntoException extends RuntimeException {
    public LimiteRichiesteRaggiuntoException() {
        super("Limite massimo di richieste consentito raggiunto");
    }
}
