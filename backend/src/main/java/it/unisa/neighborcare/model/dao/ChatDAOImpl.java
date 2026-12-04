package it.unisa.neighborcare.model.dao;

import java.sql.PreparedStatement;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import it.unisa.neighborcare.model.entity.Chat;

@Repository
public class ChatDAOImpl implements ChatDAO {
    private final JdbcTemplate jdbcTemplate;

    public ChatDAOImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public int crea(Chat chat) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        int inserite = jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO chat(id_richiesta) VALUES (?) ON CONFLICT (id_richiesta) DO NOTHING",
                new String[]{"id_chat"}
            );
            ps.setInt(1, chat.getIdRichiesta());
            return ps;
        }, keyHolder);
        Number key = inserite == 1
            ? keyHolder.getKey()
            : trovaPerRichiesta(chat.getIdRichiesta())
                .map(Chat::getIdChat)
                .orElse(null);
        if (key == null) {
            throw new IllegalStateException("Impossibile ottenere id_chat");
        }
        chat.setIdChat(key.intValue());
        return key.intValue();
    }

    @Override
    public Optional<Chat> trovaPerRichiesta(Integer idRichiesta) {
        return jdbcTemplate.query(
            "SELECT * FROM chat WHERE id_richiesta = ?",
            rs -> rs.next() ? Optional.of(mappa(rs)) : Optional.empty(),
            idRichiesta
        );
    }

    private Chat mappa(java.sql.ResultSet rs) throws java.sql.SQLException {
        Chat chat = new Chat();
        chat.setIdChat(rs.getInt("id_chat"));
        chat.setIdRichiesta(rs.getInt("id_richiesta"));
        return chat;
    }
}
