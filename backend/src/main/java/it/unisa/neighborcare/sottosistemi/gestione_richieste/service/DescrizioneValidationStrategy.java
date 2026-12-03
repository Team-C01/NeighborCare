package it.unisa.neighborcare.sottosistemi.gestione_richieste.service;

public class DescrizioneValidationStrategy implements ValidationStrategy {
    @Override
    public boolean valida(String valore) {
        if (valore == null) {
            return false;
        }
        String descrizione = valore.trim();
        return descrizione.length() >= 10 && descrizione.length() <= 1025;
    }
}
