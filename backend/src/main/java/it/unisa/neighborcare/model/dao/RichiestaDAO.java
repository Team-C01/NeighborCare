package it.unisa.neighborcare.model.dao;

import java.util.List;
import java.util.Optional;

import it.unisa.neighborcare.model.entity.Richiesta;
import it.unisa.neighborcare.model.entity.StatoRichiesta;

public interface RichiestaDAO {
    int crea(Richiesta richiesta);
    Optional<Richiesta> trovaPerId(Integer idRichiesta);
    Optional<Richiesta> trovaPerCodice(String codiceRichiesta);
    List<Richiesta> trovaPerBeneficiario(Integer idBeneficiario);
    boolean assegnaNeighbor(Integer idRichiesta, Integer idNeighbor);
    boolean aggiornaStato(Integer idRichiesta, StatoRichiesta stato);
}
