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
    List<Richiesta> trovaPerNeighbor(Integer idNeighbor);
    List<Richiesta> trovaInAttesaPerComunita(Integer idComunita);
    int prossimoIdRichiesta();
    @Deprecated
    default int contaPerPrefissoCodice(String prefissoCodice) {
        throw new UnsupportedOperationException("La numerazione delle richieste usa la sequence globale");
    }
    boolean assegnaNeighbor(Integer idRichiesta, Integer idNeighbor);
    boolean aggiornaStato(Integer idRichiesta, StatoRichiesta stato);
    boolean haRichiesteInCarico(Integer idNeighbor);
}
