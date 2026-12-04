package it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.service;

public class IAServiceNonDisponibileException extends RuntimeException {
    public IAServiceNonDisponibileException() {
        super("Servizio di elaborazione IA non disponibile");
    }

    public IAServiceNonDisponibileException(Throwable causa) {
        super("Servizio di elaborazione IA non disponibile", causa);
    }
}
