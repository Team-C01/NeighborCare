package it.unisa.neighborcare.model.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import it.unisa.neighborcare.model.entity.Messaggio;

@Repository
public class MessaggioDAOImpl implements MessaggioDAO {
    private final JdbcTemplate jdbcTemplate;

    public MessaggioDAOImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public int inserisci(Messaggio messaggio) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO messaggio(testo, data_ora, id_chat, id_mittente) VALUES (?, COALESCE(?, CURRENT_TIMESTAMP), ?, ?)",
                new String[]{"id_messaggio"}
            );
            ps.setString(1, messaggio.getTesto());
            ps.setObject(2, messaggio.getDataOra());
            ps.setInt(3, messaggio.getIdChat());
            ps.setInt(4, messaggio.getIdMittente());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("Impossibile ottenere id_messaggio generato");
        }
        messaggio.setIdMessaggio(key.intValue());
        return key.intValue();
    }

    @Override
    public List<Messaggio> trovaPerChat(Integer idChat) {
        return jdbcTemplate.query(
            "SELECT * FROM messaggio WHERE id_chat = ? ORDER BY data_ora ASC, id_messaggio ASC",
            (rs, rowNum) -> mappa(rs),
            idChat
        );
    }

    private Messaggio mappa(ResultSet rs) throws SQLException {
        Messaggio messaggio = new Messaggio();
        messaggio.setIdMessaggio(rs.getInt("id_messaggio"));
        messaggio.setTesto(rs.getString("testo"));
        messaggio.setDataOra(rs.getTimestamp("data_ora").toLocalDateTime());
        messaggio.setIdChat(rs.getInt("id_chat"));
        messaggio.setIdMittente(rs.getInt("id_mittente"));
        return messaggio;
    }
}
