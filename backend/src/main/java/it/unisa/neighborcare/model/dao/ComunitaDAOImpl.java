package it.unisa.neighborcare.model.dao;

import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import it.unisa.neighborcare.model.entity.Comunita;
import it.unisa.neighborcare.model.entity.ComunitaConCoordinatore;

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
    public boolean esisteConCoordinatore(Integer idComunita) {
        Boolean esiste = jdbcTemplate.queryForObject(
            "SELECT EXISTS (SELECT 1 FROM comunita c "
                + "JOIN coordinatore co ON co.id_comunita = c.id_comunita "
                + "WHERE c.id_comunita = ?)",
            Boolean.class,
            idComunita
        );
        return Boolean.TRUE.equals(esiste);
    }

    @Override
    public List<ComunitaConCoordinatore> cercaPerParole(List<String> parole) {
        if (parole.isEmpty()) {
            return List.of();
        }

        StringBuilder sql = new StringBuilder(
            "SELECT c.id_comunita, c.nome, u.nome AS nome_coordinatore, "
                + "u.cognome AS cognome_coordinatore "
                + "FROM comunita c "
                + "JOIN coordinatore co ON co.id_comunita = c.id_comunita "
                + "JOIN utente_registrato u ON u.id_utente = co.id_utente "
                + "WHERE "
        );
        List<Object> parametri = new ArrayList<>();
        for (int indice = 0; indice < parole.size(); indice++) {
            if (indice > 0) {
                sql.append(" AND ");
            }
            sql.append(
                "concat_ws(' ', c.nome, u.nome, u.cognome) ILIKE ? ESCAPE '!'"
            );
            String parola = parole.get(indice)
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
            parametri.add("%" + parola + "%");
        }
        sql.append(" ORDER BY c.nome, u.cognome, u.nome LIMIT 20");

        return jdbcTemplate.query(sql.toString(), rs -> {
            List<ComunitaConCoordinatore> risultati = new ArrayList<>();
            while (rs.next()) {
                risultati.add(new ComunitaConCoordinatore(
                    rs.getInt("id_comunita"),
                    rs.getString("nome"),
                    rs.getString("nome_coordinatore"),
                    rs.getString("cognome_coordinatore")
                ));
            }
            return risultati;
        }, parametri.toArray());
    }

    private Comunita mappa(java.sql.ResultSet rs) throws java.sql.SQLException {
        Comunita comunita = new Comunita();
        comunita.setIdComunita(rs.getInt("id_comunita"));
        comunita.setIdentificativo(rs.getString("identificativo"));
        comunita.setNome(rs.getString("nome"));
        return comunita;
    }
}
