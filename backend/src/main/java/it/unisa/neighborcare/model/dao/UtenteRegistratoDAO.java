package it.unisa.neighborcare.model.dao;

import java.util.List;
import java.util.Optional;

import it.unisa.neighborcare.model.entity.UtenteRegistrato;

public interface UtenteRegistratoDAO {
    int inserisci(UtenteRegistrato utente);
    Optional<UtenteRegistrato> trovaPerId(Integer idUtente);
    Optional<UtenteRegistrato> trovaPerEmail(String email);
    List<UtenteRegistrato> cercaNeighborPerNome(String nome);
}
