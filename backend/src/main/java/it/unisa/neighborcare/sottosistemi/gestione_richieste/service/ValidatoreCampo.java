package it.unisa.neighborcare.sottosistemi.gestione_richieste.service;

public class ValidatoreCampo {
    private ValidationStrategy strategia;

    public void setStrategia(ValidationStrategy strategia) {
        this.strategia = strategia;
    }

    public boolean eseguiValidazione(String valore) {
        if (strategia == null) {
            throw new IllegalStateException("Strategia di validazione non configurata");
        }
        return strategia.valida(valore);
    }
}
