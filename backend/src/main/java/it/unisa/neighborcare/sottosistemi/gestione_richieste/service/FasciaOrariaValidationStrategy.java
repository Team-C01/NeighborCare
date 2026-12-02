package it.unisa.neighborcare.sottosistemi.gestione_richieste.service;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class FasciaOrariaValidationStrategy implements ValidationStrategy {
    private static final DateTimeFormatter ORE = DateTimeFormatter.ofPattern("H:mm");

    @Override
    public boolean valida(String valore) {
        if (valore == null) {
            return false;
        }
        String[] estremi = valore.split("\\s*-\\s*", -1);
        if (estremi.length != 2) {
            return false;
        }
        try {
            LocalTime inizio = LocalTime.parse(estremi[0], ORE);
            LocalTime fine = LocalTime.parse(estremi[1], ORE);
            return fine.equals(inizio.plusMinutes(60));
        } catch (DateTimeParseException errore) {
            return false;
        }
    }
}
