package it.unisa.neighborcare.sottosistemi.gestione_richieste.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

public class DataValidationStrategy implements ValidationStrategy {
    private static final DateTimeFormatter DATA = new DateTimeFormatterBuilder()
        .appendPattern("dd/MM/uuuu")
        .toFormatter()
        .withResolverStyle(ResolverStyle.STRICT);

    @Override
    public boolean valida(String valore) {
        try {
            parseData(valore);
            return true;
        } catch (IllegalArgumentException errore) {
            return false;
        }
    }

    static LocalDate parseData(String valore) {
        if (valore == null || valore.isBlank()) {
            throw new IllegalArgumentException("Data mancante");
        }
        try {
            return LocalDate.parse(valore, DATA);
        } catch (DateTimeParseException errore) {
            throw new IllegalArgumentException("Formato data non valido", errore);
        }
    }
}
