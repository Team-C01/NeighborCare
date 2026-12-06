package it.unisa.neighborcare.model.dao;

import java.util.Optional;
import java.util.List;

import it.unisa.neighborcare.model.entity.ComunitaConCoordinatore;
import it.unisa.neighborcare.model.entity.Comunita;

public interface ComunitaDAO {
    int inserisci(Comunita comunita);
    Optional<Comunita> trovaPerId(Integer idComunita);
    boolean esisteConCoordinatore(Integer idComunita);
    List<ComunitaConCoordinatore> cercaPerParole(List<String> parole);
}
