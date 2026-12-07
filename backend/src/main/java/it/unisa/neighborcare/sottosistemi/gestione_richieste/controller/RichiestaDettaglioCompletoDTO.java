package it.unisa.neighborcare.sottosistemi.gestione_richieste.controller;

import java.time.LocalDateTime;

import it.unisa.neighborcare.model.entity.Beneficiario;
import it.unisa.neighborcare.model.entity.Richiesta;

public record RichiestaDettaglioCompletoDTO(
    String codiceRichiesta,
    String tipologiaCommissione,
    String descrizione,
    String luogoRitiro,
    String luogoConsegna,
    LocalDateTime dataRitiro,
    LocalDateTime inizioFasciaRitiro,
    LocalDateTime fineFasciaRitiro,
    LocalDateTime inizioFasciaConsegna,
    LocalDateTime fineFasciaConsegna,
    String nomeBeneficiario,
    String cognomeBeneficiario
) {
    public static RichiestaDettaglioCompletoDTO daEntita(Richiesta richiesta, Beneficiario beneficiario) {
        return new RichiestaDettaglioCompletoDTO(
            richiesta.getCodiceRichiesta(),
            richiesta.getTipologiaCommissione(),
            richiesta.getDescrizione(),
            richiesta.getLuogoRitiro(),
            richiesta.getLuogoConsegna(),
            richiesta.getDataRitiro(),
            richiesta.getInizioFasciaRitiro(),
            richiesta.getFineFasciaRitiro(),
            richiesta.getInizioFasciaConsegna(),
            richiesta.getFineFasciaConsegna(),
            beneficiario.getNome(),
            beneficiario.getCognome()
        );
    }
}
