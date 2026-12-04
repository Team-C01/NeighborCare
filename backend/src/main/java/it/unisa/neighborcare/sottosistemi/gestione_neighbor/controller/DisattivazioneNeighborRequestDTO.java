package it.unisa.neighborcare.sottosistemi.gestione_neighbor.controller;

import it.unisa.neighborcare.sottosistemi.gestione_neighbor.service.MotivoDisattivazione;

public record DisattivazioneNeighborRequestDTO(
    MotivoDisattivazione motivoDisattivazione,
    String note
) {
}
