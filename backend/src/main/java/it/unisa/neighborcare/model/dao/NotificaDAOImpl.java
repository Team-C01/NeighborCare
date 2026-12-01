package it.unisa.neighborcare.model.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import it.unisa.neighborcare.model.entity.Notifica;
import it.unisa.neighborcare.model.entity.TipoNotifica;

@Repository
public class NotificaDAOImpl implements NotificaDAO {
    private final JdbcTemplate jdbcTemplate;

    public NotificaDAOImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public int inserisci(Notifica notifica) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO notifica(codice_notifica, titolo, testo, tipo_notifica, data_ora, id_destinatario) VALUES (?, ?, ?, ?, COALESCE(?, CURRENT_TIMESTAMP), ?)",
                new String[]{"id_notifica"}
            );
            ps.setString(1, notifica.getCodiceNotifica());
            ps.setString(2, notifica.getTitolo());
            ps.setString(3, notifica.getTesto());
            ps.setString(4, notifica.getTipoNotifica().name());
            ps.setObject(5, notifica.getDataOra());
            ps.setInt(6, notifica.getIdDestinatario());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("Impossibile ottenere id_notifica generato");
        }
        notifica.setIdNotifica(key.intValue());
        return key.intValue();
    }

    @Override
    public List<Notifica> trovaPerDestinatario(Integer idDestinatario) {
        return jdbcTemplate.query(
            "SELECT * FROM notifica WHERE id_destinatario = ? ORDER BY data_ora DESC",
            (rs, rowNum) -> mappa(rs),
            idDestinatario
        );
    }

    private Notifica mappa(ResultSet rs) throws SQLException {
        Notifica notifica = new Notifica();
        notifica.setIdNotifica(rs.getInt("id_notifica"));
        notifica.setCodiceNotifica(rs.getString("codice_notifica"));
        notifica.setTitolo(rs.getString("titolo"));
        notifica.setTesto(rs.getString("testo"));
        notifica.setTipoNotifica(TipoNotifica.valueOf(rs.getString("tipo_notifica")));
        notifica.setDataOra(rs.getTimestamp("data_ora").toLocalDateTime());
        notifica.setIdDestinatario(rs.getInt("id_destinatario"));
        return notifica;
    }
}
