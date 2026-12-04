package it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.service;

public class DatiIAInvalidiException extends RuntimeException {
    public DatiIAInvalidiException() {
        super("L'audio non ha prodotto dati interpretabili");
    }

    public DatiIAInvalidiException(Throwable causa) {
        super("L'audio non ha prodotto dati interpretabili", causa);
    }
}
