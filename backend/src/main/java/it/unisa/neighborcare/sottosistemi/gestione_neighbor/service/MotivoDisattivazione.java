package it.unisa.neighborcare.sottosistemi.gestione_neighbor.service;

public enum MotivoDisattivazione {
    DIMISSIONI_VOLONTARIE("Dimissioni volontarie"),
    INATTIVITA_PROLUNGATA("Inattività prolungata"),
    VIOLAZIONE_DEL_REGOLAMENTO("Violazione del regolamento"),
    TRASFERIMENTO_ALTRA_COMUNITA("Trasferimento in un'altra comunità"),
    ALTRO("Altro");

    private final String descrizione;

    MotivoDisattivazione(String descrizione) {
        this.descrizione = descrizione;
    }

    public String getDescrizione() {
        return descrizione;
    }
}
