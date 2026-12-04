package it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.dto;

public record DatiRichiestaDTO(
    String tipologiaCommissione,
    String descrizione,
    String luogoRitiro,
    String luogoConsegna,
    String dataRitiro,
    String dataConsegna,
    String fasciaOrariaRitiro,
    String fasciaOrariaConsegna
) {}
