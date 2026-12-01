package it.unisa.neighborcare.model.dao;

import java.util.Optional;

import it.unisa.neighborcare.model.entity.Comunita;

public interface ComunitaDAO {
    int inserisci(Comunita comunita);
    Optional<Comunita> trovaPerId(Integer idComunita);
    Optional<Comunita> trovaPerIdentificativo(String identificativo);
}
