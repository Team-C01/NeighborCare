package it.unisa.neighborcare.sottosistemi.gestione_comunicazione.service;

import it.unisa.neighborcare.model.entity.Chat;
import it.unisa.neighborcare.model.entity.Richiesta;

public record ChatAccesso(Chat chat, Richiesta richiesta, boolean solaLettura) {
}
