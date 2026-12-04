package it.unisa.neighborcare.sottosistemi.gestione_neighbor.service;

public enum MotivoDisattivazione {
    DIMISSIONI_VOLONTARIE("Dimissioni volontarie");

    private final String descrizione;

    MotivoDisattivazione(String descrizione) {
        this.descrizione = descrizione;
    }

    public String getDescrizione() {
        return descrizione;
    }
}
