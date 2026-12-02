package it.unisa.neighborcare.model.dao;

import java.util.Optional;

import it.unisa.neighborcare.model.entity.Neighbor;
import it.unisa.neighborcare.model.entity.StatoNeighbor;

public interface NeighborDAO {
    int inserisci(Neighbor neighbor);
    Optional<Neighbor> trovaPerCodice(String codiceNeighbor);
    Optional<Neighbor> trovaPerIdUtente(Integer idUtente);
    boolean aggiornaStato(String codiceNeighbor, StatoNeighbor stato);
    boolean disattiva(String codiceNeighbor, String motivoDisattivazione);
}
