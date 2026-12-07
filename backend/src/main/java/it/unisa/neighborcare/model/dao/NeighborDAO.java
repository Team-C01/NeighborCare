package it.unisa.neighborcare.model.dao;

import java.util.List;
import java.util.Optional;

import it.unisa.neighborcare.model.entity.Neighbor;
import it.unisa.neighborcare.model.entity.StatoNeighbor;

public interface NeighborDAO {
    int inserisci(Neighbor neighbor);
    void inserisciConUtenteEsistente(Neighbor neighbor);
    Optional<Neighbor> trovaPerCodice(String codiceNeighbor);
    Optional<Neighbor> trovaPerIdUtente(Integer idUtente);
    Optional<Neighbor> trovaPerIdUtenteConLock(Integer idUtente);
    List<Neighbor> trovaInAttesaPerComunita(Integer idComunita);
    Optional<Neighbor> trovaInAttesaPerCodiceEComunita(String codiceNeighbor, Integer idComunita);
    List<Neighbor> trovaVerificatiPerComunita(Integer idComunita);
    Optional<Neighbor> trovaVerificatoPerCodiceEComunita(String codiceNeighbor, Integer idComunita);
    boolean aggiornaStato(String codiceNeighbor, StatoNeighbor stato);
    boolean aggiornaStatoInAttesa(String codiceNeighbor, Integer idComunita, StatoNeighbor stato);
    boolean disattiva(String codiceNeighbor, String motivoDisattivazione);
}
