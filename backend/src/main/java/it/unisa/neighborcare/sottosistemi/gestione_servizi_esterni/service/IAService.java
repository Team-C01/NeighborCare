package it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.service;

import it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.dto.DatiRichiestaDTO;

public interface IAService {
    DatiRichiestaDTO inviaAudio(byte[] audio);
}
