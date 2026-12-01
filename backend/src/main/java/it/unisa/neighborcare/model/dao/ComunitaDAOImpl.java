package it.unisa.neighborcare.model.dao;

import java.sql.PreparedStatement;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import it.unisa.neighborcare.model.entity.Comunita;

@Repository
public class ComunitaDAOImpl implements ComunitaDAO {
    private final JdbcTemplate jdbcTemplate;

    public ComunitaDAOImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public int inserisci(Comunita comunita) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO comunita(identificativo, nome) VALUES (?, ?)",
                new String[]{"id_comunita"}
            );
            ps.setString(1, comunita.getIdentificativo());
            ps.setString(2, comunita.getNome());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("Impossibile ottenere id_comunita generato");
        }
        comunita.setIdComunita(key.intValue());
        return key.intValue();
    }

    @Override
    public Optional<Comunita> trovaPerId(Integer idComunita) {
        return jdbcTemplate.query(
            "SELECT * FROM comunita WHERE id_comunita = ?",
            rs -> rs.next() ? Optional.of(mappa(rs)) : Optional.empty(),
            idComunita
        );
    }

    @Override
    public Optional<Comunita> trovaPerIdentificativo(String identificativo) {
        return jdbcTemplate.query(
            "SELECT * FROM comunita WHERE identificativo = ?",
            rs -> rs.next() ? Optional.of(mappa(rs)) : Optional.empty(),
            identificativo
        );
    }

    private Comunita mappa(java.sql.ResultSet rs) throws java.sql.SQLException {
        Comunita comunita = new Comunita();
        comunita.setIdComunita(rs.getInt("id_comunita"));
        comunita.setIdentificativo(rs.getString("identificativo"));
        comunita.setNome(rs.getString("nome"));
        return comunita;
    }
}
