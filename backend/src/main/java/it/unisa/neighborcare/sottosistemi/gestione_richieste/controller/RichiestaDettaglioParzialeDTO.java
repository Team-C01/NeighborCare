package it.unisa.neighborcare.sottosistemi.gestione_richieste.controller;

import java.time.LocalDateTime;
import java.util.regex.Pattern;

import it.unisa.neighborcare.model.entity.Richiesta;

public record RichiestaDettaglioParzialeDTO(
    String codiceRichiesta,
    String luogoRitiro,
    String luogoConsegna,
    LocalDateTime inizioFasciaConsegna,
    LocalDateTime fineFasciaConsegna
) {
    private static final Pattern NUMERO = Pattern.compile("(?<![\\p{L}\\p{N}])\\d+[\\p{L}]?(?:/\\d+[\\p{L}]?)?(?![\\p{L}\\p{N}])");

    public static RichiestaDettaglioParzialeDTO daEntita(Richiesta richiesta) {
        return new RichiestaDettaglioParzialeDTO(
            richiesta.getCodiceRichiesta(),
            oscuraNumeri(richiesta.getLuogoRitiro()),
            oscuraNumeri(richiesta.getLuogoConsegna()),
            richiesta.getInizioFasciaConsegna(),
            richiesta.getFineFasciaConsegna()
        );
    }

    private static String oscuraNumeri(String indirizzo) {
        return indirizzo == null ? null : NUMERO.matcher(indirizzo).replaceAll("civico oscurato");
    }
}
