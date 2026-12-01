package it.unisa.neighborcare.model.dao;

import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import it.unisa.neighborcare.model.entity.Coordinatore;

@Repository
public class CoordinatoreDAOImpl implements CoordinatoreDAO {
    private final JdbcTemplate jdbcTemplate;
    private final UtenteRegistratoDAO utenteRegistratoDAO;

    public CoordinatoreDAOImpl(JdbcTemplate jdbcTemplate, UtenteRegistratoDAO utenteRegistratoDAO) {
        this.jdbcTemplate = jdbcTemplate;
        this.utenteRegistratoDAO = utenteRegistratoDAO;
    }

    @Override
    @Transactional
    public int inserisci(Coordinatore coordinatore) {
        int idUtente = utenteRegistratoDAO.inserisci(coordinatore);
        jdbcTemplate.update(
            "INSERT INTO coordinatore(id_utente, codice_coordinatore, id_comunita) VALUES (?, ?, ?)",
            idUtente,
            coordinatore.getCodiceCoordinatore(),
            coordinatore.getIdComunita()
        );
        return idUtente;
    }

    @Override
    public Optional<Coordinatore> trovaPerCodice(Integer codiceCoordinatore) {
        return jdbcTemplate.query(
            "SELECT u.*, c.* FROM coordinatore c JOIN utente_registrato u ON u.id_utente = c.id_utente WHERE c.codice_coordinatore = ?",
            rs -> rs.next() ? Optional.of(mappaCoordinatore(rs)) : Optional.empty(),
            codiceCoordinatore
        );
    }

    @Override
    public Optional<Coordinatore> trovaPerIdUtente(Integer idUtente) {
        return jdbcTemplate.query(
            "SELECT u.*, c.* FROM coordinatore c JOIN utente_registrato u ON u.id_utente = c.id_utente WHERE c.id_utente = ?",
            rs -> rs.next() ? Optional.of(mappaCoordinatore(rs)) : Optional.empty(),
            idUtente
        );
    }

    private Coordinatore mappaCoordinatore(java.sql.ResultSet rs) throws java.sql.SQLException {
        Coordinatore coordinatore = new Coordinatore();
        coordinatore.setIdUtente(rs.getInt("id_utente"));
        coordinatore.setNome(rs.getString("nome"));
        coordinatore.setCognome(rs.getString("cognome"));
        if (rs.getDate("data_nascita") != null) {
            coordinatore.setDataNascita(rs.getDate("data_nascita").toLocalDate());
        }
        coordinatore.setIndirizzo(rs.getString("indirizzo"));
        coordinatore.setEmail(rs.getString("email"));
        coordinatore.setPasswordHash(rs.getString("password_hash"));
        coordinatore.setCodiceCoordinatore(rs.getInt("codice_coordinatore"));
        coordinatore.setIdComunita(rs.getInt("id_comunita"));
        return coordinatore;
    }
}
