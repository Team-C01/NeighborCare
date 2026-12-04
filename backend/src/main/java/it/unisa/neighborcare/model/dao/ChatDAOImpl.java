package it.unisa.neighborcare.model.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Savepoint;
import java.util.Optional;

import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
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
        return jdbcTemplate.execute((ConnectionCallback<Integer>) connection -> {
            Savepoint savepoint = connection.getAutoCommit() ? null : connection.setSavepoint();
            int idChat;
            try {
                try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO chat(id_richiesta) VALUES (?)",
                    new String[]{"id_chat"}
                )) {
                    statement.setInt(1, chat.getIdRichiesta());
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new IllegalStateException("Impossibile ottenere id_chat");
                        }
                        idChat = keys.getInt(1);
                    }
                }
                if (savepoint != null) {
                    connection.releaseSavepoint(savepoint);
                }
                chat.setIdChat(idChat);
                return idChat;
            } catch (SQLException exception) {
                if (savepoint != null) {
                    try {
                        connection.rollback(savepoint);
                    } catch (SQLException rollbackException) {
                        exception.addSuppressed(rollbackException);
                    }
                }
                throw exception;
            }
        });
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
