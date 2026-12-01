package it.unisa.neighborcare.model.dao;

import java.util.Optional;

import it.unisa.neighborcare.model.entity.Coordinatore;

public interface CoordinatoreDAO {
    int inserisci(Coordinatore coordinatore);
    Optional<Coordinatore> trovaPerCodice(Integer codiceCoordinatore);
    Optional<Coordinatore> trovaPerIdUtente(Integer idUtente);
}
