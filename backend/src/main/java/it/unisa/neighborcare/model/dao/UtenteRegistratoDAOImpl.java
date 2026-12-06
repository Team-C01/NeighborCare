package it.unisa.neighborcare.model.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import it.unisa.neighborcare.model.entity.UtenteRegistrato;

@Repository
public class UtenteRegistratoDAOImpl implements UtenteRegistratoDAO {
    private final JdbcTemplate jdbcTemplate;

    public UtenteRegistratoDAOImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public int inserisci(UtenteRegistrato utente) {
        String sql = "INSERT INTO utente_registrato(nome, cognome, data_nascita, indirizzo, email, password_hash) VALUES (?, ?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id_utente"});
            ps.setString(1, utente.getNome());
            ps.setString(2, utente.getCognome());
            ps.setObject(3, utente.getDataNascita());
            ps.setString(4, utente.getIndirizzo());
            ps.setString(5, utente.getEmail().toLowerCase(Locale.ROOT));
            ps.setString(6, utente.getPasswordHash());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("Impossibile ottenere id_utente generato");
        }
        utente.setIdUtente(key.intValue());
        return key.intValue();
    }

    @Override
    public Optional<UtenteRegistrato> trovaPerId(Integer idUtente) {
        return jdbcTemplate.query(
            "SELECT * FROM utente_registrato WHERE id_utente = ?",
            rs -> rs.next() ? Optional.of(mappaUtente(rs)) : Optional.empty(),
            idUtente
        );
    }

    @Override
    public Optional<UtenteRegistrato> trovaPerEmail(String email) {
        return jdbcTemplate.query(
            "SELECT * FROM utente_registrato WHERE lower(email) = lower(?)",
            rs -> rs.next() ? Optional.of(mappaUtente(rs)) : Optional.empty(),
            email
        );
    }

    @Override
    public List<UtenteRegistrato> cercaNeighborPerNome(String nome) {
        return jdbcTemplate.query(
            "SELECT u.* FROM utente_registrato u JOIN neighbor n ON n.id_utente = u.id_utente WHERE u.nome ILIKE ?",
            rs -> {
                List<UtenteRegistrato> neighbors = new ArrayList<>();
                while (rs.next()) {
                    neighbors.add(mappaUtente(rs));
                }
                return neighbors;
            },
            "%" + nome + "%"
        );
    }

    private UtenteRegistrato mappaUtente(ResultSet rs) throws SQLException {
        UtenteRegistrato utente = new UtenteRegistrato();
        utente.setIdUtente(rs.getInt("id_utente"));
        utente.setNome(rs.getString("nome"));
        utente.setCognome(rs.getString("cognome"));
        if (rs.getDate("data_nascita") != null) {
            utente.setDataNascita(rs.getDate("data_nascita").toLocalDate());
        }
        utente.setIndirizzo(rs.getString("indirizzo"));
        utente.setEmail(rs.getString("email"));
        utente.setPasswordHash(rs.getString("password_hash"));
        return utente;
    }
}
