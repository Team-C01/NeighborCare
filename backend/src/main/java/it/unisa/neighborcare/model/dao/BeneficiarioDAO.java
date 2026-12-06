package it.unisa.neighborcare.model.dao;

import java.util.Optional;

import it.unisa.neighborcare.model.entity.Beneficiario;

public interface BeneficiarioDAO {
    int inserisci(Beneficiario beneficiario);
    void inserisciConUtenteEsistente(Beneficiario beneficiario);
    Optional<Beneficiario> trovaPerCodice(String codiceBeneficiario);
    Optional<Beneficiario> trovaPerIdUtente(Integer idUtente);
}
