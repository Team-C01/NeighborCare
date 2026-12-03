package it.unisa.neighborcare.sottosistemi.gestione_richieste.service;

public class CampoObbligatorioStrategy implements ValidationStrategy {
    @Override
    public boolean valida(String valore) {
        return valore != null && !valore.trim().isEmpty();
    }
}
