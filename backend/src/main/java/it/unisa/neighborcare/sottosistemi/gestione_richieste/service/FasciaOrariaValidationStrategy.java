package it.unisa.neighborcare.sottosistemi.gestione_richieste.service;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

public class FasciaOrariaValidationStrategy implements ValidationStrategy {
    private static final DateTimeFormatter ORE =
        DateTimeFormatter.ofPattern("H:mm").withResolverStyle(ResolverStyle.STRICT);

    @Override
    public boolean valida(String valore) {
        try {
            parse(valore);
            return true;
        } catch (DateTimeParseException | IllegalArgumentException errore) {
            return false;
        }
    }

    static LocalTime inizio(String valore) {
        return parse(valore).inizio();
    }

    static LocalTime fine(String valore) {
        return parse(valore).fine();
    }

    private static Fascia parse(String valore) {
        if (valore == null || valore.isBlank()) {
            throw new IllegalArgumentException("Fascia oraria mancante");
        }
        String[] estremi = valore.split("\\s*[-–]\\s*", -1);
        if (estremi.length != 2) {
            throw new IllegalArgumentException("Formato fascia oraria non valido");
        }
        LocalTime inizio = LocalTime.parse(estremi[0], ORE);
        LocalTime fine = LocalTime.parse(estremi[1], ORE);
        if (inizio.getMinute() != 0
            || inizio.getHour() < 8
            || inizio.getHour() > 18
            || !fine.equals(inizio.plusMinutes(60))) {
            throw new IllegalArgumentException("Fascia oraria non ammessa");
        }
        return new Fascia(inizio, fine);
    }

    private record Fascia(LocalTime inizio, LocalTime fine) {}
}
