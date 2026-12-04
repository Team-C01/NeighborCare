package it.unisa.neighborcare.sottosistemi.gestione_comunicazione.controller;

import java.util.List;

import it.unisa.neighborcare.sottosistemi.gestione_comunicazione.service.ChatAccesso;

public record ChatDTO(
    Integer idChat,
    Integer idRichiesta,
    boolean solaLettura,
    List<MessaggioDTO> messaggi
) {
    public static ChatDTO daAccesso(ChatAccesso accesso, List<MessaggioDTO> messaggi) {
        return new ChatDTO(
            accesso.chat().getIdChat(),
            accesso.richiesta().getIdRichiesta(),
            accesso.solaLettura(),
            List.copyOf(messaggi)
        );
    }
}
