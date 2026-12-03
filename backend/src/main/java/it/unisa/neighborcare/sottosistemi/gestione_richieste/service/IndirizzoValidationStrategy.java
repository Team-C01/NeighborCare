package it.unisa.neighborcare.sottosistemi.gestione_richieste.service;

public class IndirizzoValidationStrategy implements ValidationStrategy {
    @Override
    public boolean valida(String valore) {
        if (valore == null || valore.trim().length() > 255) {
            return false;
        }
        String[] parti = valore.trim().split(",", -1);
        return parti.length == 2
            && parti[0].trim().matches(".+\\s+\\d+[a-zA-Z]?")
            && !parti[1].trim().isEmpty();
    }
}
