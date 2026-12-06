package it.unisa.neighborcare.model.dao;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import it.unisa.neighborcare.model.entity.Beneficiario;

@Repository
public class BeneficiarioDAOImpl implements BeneficiarioDAO {
    private final JdbcTemplate jdbcTemplate;
    private final UtenteRegistratoDAO utenteRegistratoDAO;

    public BeneficiarioDAOImpl(JdbcTemplate jdbcTemplate, UtenteRegistratoDAO utenteRegistratoDAO) {
        this.jdbcTemplate = jdbcTemplate;
        this.utenteRegistratoDAO = utenteRegistratoDAO;
    }

    @Override
    @Transactional
    public int inserisci(Beneficiario beneficiario) {
        int idUtente = utenteRegistratoDAO.inserisci(beneficiario);
        beneficiario.setIdUtente(idUtente);
        inserisciConUtenteEsistente(beneficiario);
        return idUtente;
    }

    @Override
    public void inserisciConUtenteEsistente(Beneficiario beneficiario) {
        if (beneficiario.getIdUtente() == null) {
            throw new IllegalArgumentException("L'id utente del Beneficiario è obbligatorio");
        }
        jdbcTemplate.update(
            "INSERT INTO beneficiario(id_utente, codice_beneficiario, id_comunita) VALUES (?, ?, ?)",
            beneficiario.getIdUtente(),
            beneficiario.getCodiceBeneficiario(),
            beneficiario.getIdComunita()
        );
    }

    @Override
    public Optional<Beneficiario> trovaPerCodice(String codiceBeneficiario) {
        return jdbcTemplate.query(
            "SELECT u.*, b.* FROM beneficiario b JOIN utente_registrato u ON u.id_utente = b.id_utente WHERE b.codice_beneficiario = ?",
            rs -> rs.next() ? Optional.of(mappaBeneficiario(rs)) : Optional.empty(),
            codiceBeneficiario
        );
    }

    @Override
    public Optional<Beneficiario> trovaPerIdUtente(Integer idUtente) {
        return jdbcTemplate.query(
            "SELECT u.*, b.* FROM beneficiario b JOIN utente_registrato u ON u.id_utente = b.id_utente WHERE b.id_utente = ?",
            rs -> rs.next() ? Optional.of(mappaBeneficiario(rs)) : Optional.empty(),
            idUtente
        );
    }

    private Beneficiario mappaBeneficiario(ResultSet rs) throws SQLException {
        Beneficiario beneficiario = new Beneficiario();
        beneficiario.setIdUtente(rs.getInt("id_utente"));
        beneficiario.setNome(rs.getString("nome"));
        beneficiario.setCognome(rs.getString("cognome"));
        if (rs.getDate("data_nascita") != null) {
            beneficiario.setDataNascita(rs.getDate("data_nascita").toLocalDate());
        }
        beneficiario.setIndirizzo(rs.getString("indirizzo"));
        beneficiario.setEmail(rs.getString("email"));
        beneficiario.setPasswordHash(rs.getString("password_hash"));
        beneficiario.setCodiceBeneficiario(rs.getString("codice_beneficiario"));
        beneficiario.setIdComunita(rs.getInt("id_comunita"));
        return beneficiario;
    }
}
