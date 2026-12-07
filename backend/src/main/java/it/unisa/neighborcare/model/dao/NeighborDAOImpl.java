package it.unisa.neighborcare.model.dao;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import it.unisa.neighborcare.model.entity.Neighbor;
import it.unisa.neighborcare.model.entity.StatoNeighbor;
import it.unisa.neighborcare.model.entity.UtenteRegistrato;

@Repository
public class NeighborDAOImpl implements NeighborDAO {
    private final JdbcTemplate jdbcTemplate;
    private final UtenteRegistratoDAO utenteRegistratoDAO;

    public NeighborDAOImpl(JdbcTemplate jdbcTemplate, UtenteRegistratoDAO utenteRegistratoDAO) {
        this.jdbcTemplate = jdbcTemplate;
        this.utenteRegistratoDAO = utenteRegistratoDAO;
    }

    @Override
    @Transactional
    public int inserisci(Neighbor neighbor) {
        int idUtente = utenteRegistratoDAO.inserisci(neighbor);
        neighbor.setIdUtente(idUtente);
        inserisciConUtenteEsistente(neighbor);
        return idUtente;
    }

    @Override
    public void inserisciConUtenteEsistente(Neighbor neighbor) {
        if (neighbor.getIdUtente() == null) {
            throw new IllegalArgumentException("L'id utente del Neighbor è obbligatorio");
        }
        jdbcTemplate.update(
            "INSERT INTO neighbor(id_utente, codice_neighbor, stato_neighbor, tipo_documento, codice_documento, immagine_documento, motivo_disattivazione, id_comunita) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
            neighbor.getIdUtente(),
            neighbor.getCodiceNeighbor(),
            neighbor.getStatoNeighbor().name(),
            neighbor.getTipoDocumento(),
            neighbor.getCodiceDocumento(),
            neighbor.getImmagineDocumento(),
            neighbor.getMotivoDisattivazione(),
            neighbor.getIdComunita()
        );
    }

    @Override
    public Optional<Neighbor> trovaPerCodice(String codiceNeighbor) {
        return jdbcTemplate.query(
            "SELECT u.*, n.* FROM neighbor n JOIN utente_registrato u ON u.id_utente = n.id_utente WHERE n.codice_neighbor = ?",
            rs -> rs.next() ? Optional.of(mappaNeighbor(rs)) : Optional.empty(),
            codiceNeighbor
        );
    }

    @Override
    public Optional<Neighbor> trovaPerIdUtente(Integer idUtente) {
        return jdbcTemplate.query(
            "SELECT u.*, n.* FROM neighbor n JOIN utente_registrato u ON u.id_utente = n.id_utente WHERE n.id_utente = ?",
            rs -> rs.next() ? Optional.of(mappaNeighbor(rs)) : Optional.empty(),
            idUtente
        );
    }

    @Override
    public Optional<Neighbor> trovaPerIdUtenteConLock(Integer idUtente) {
        return jdbcTemplate.query(
            "SELECT u.*, n.* FROM neighbor n JOIN utente_registrato u ON u.id_utente = n.id_utente WHERE n.id_utente = ? FOR UPDATE OF n",
            rs -> rs.next() ? Optional.of(mappaNeighbor(rs)) : Optional.empty(),
            idUtente
        );
    }

    @Override
    public List<Neighbor> trovaInAttesaPerComunita(Integer idComunita) {
        return jdbcTemplate.query(
            "SELECT u.*, n.* FROM neighbor n JOIN utente_registrato u ON u.id_utente = n.id_utente WHERE n.id_comunita = ? AND n.stato_neighbor = ? ORDER BY u.cognome, u.nome, n.codice_neighbor",
            (rs, rowNum) -> mappaNeighbor(rs),
            idComunita,
            StatoNeighbor.IN_ATTESA_DI_VERIFICA.name()
        );
    }

    @Override
    public Optional<Neighbor> trovaInAttesaPerCodiceEComunita(String codiceNeighbor, Integer idComunita) {
        return jdbcTemplate.query(
            "SELECT u.*, n.* FROM neighbor n JOIN utente_registrato u ON u.id_utente = n.id_utente WHERE n.codice_neighbor = ? AND n.id_comunita = ? AND n.stato_neighbor = ?",
            rs -> rs.next() ? Optional.of(mappaNeighbor(rs)) : Optional.empty(),
            codiceNeighbor,
            idComunita,
            StatoNeighbor.IN_ATTESA_DI_VERIFICA.name()
        );
    }

    @Override
    public List<Neighbor> trovaVerificatiPerComunita(Integer idComunita) {
        return jdbcTemplate.query(
            "SELECT u.*, n.* FROM neighbor n JOIN utente_registrato u ON u.id_utente = n.id_utente WHERE n.id_comunita = ? AND n.stato_neighbor = ? ORDER BY u.cognome, u.nome, n.codice_neighbor",
            (rs, rowNum) -> mappaNeighbor(rs),
            idComunita,
            StatoNeighbor.VERIFICATO.name()
        );
    }

    @Override
    public Optional<Neighbor> trovaVerificatoPerCodiceEComunita(String codiceNeighbor, Integer idComunita) {
        return jdbcTemplate.query(
            "SELECT u.*, n.* FROM neighbor n JOIN utente_registrato u ON u.id_utente = n.id_utente WHERE n.codice_neighbor = ? AND n.id_comunita = ? AND n.stato_neighbor = ?",
            rs -> rs.next() ? Optional.of(mappaNeighbor(rs)) : Optional.empty(),
            codiceNeighbor,
            idComunita,
            StatoNeighbor.VERIFICATO.name()
        );
    }

    @Override
    public boolean aggiornaStato(String codiceNeighbor, StatoNeighbor stato) {
        StatoNeighbor statoPrecedente = switch (stato) {
            case IN_ATTESA_DI_VERIFICA -> StatoNeighbor.RIFIUTATO;
            case VERIFICATO, RIFIUTATO -> StatoNeighbor.IN_ATTESA_DI_VERIFICA;
            case DISATTIVATO -> StatoNeighbor.VERIFICATO;
        };
        return jdbcTemplate.update(
            "UPDATE neighbor SET stato_neighbor = ? WHERE codice_neighbor = ? AND stato_neighbor = ?",
            stato.name(),
            codiceNeighbor,
            statoPrecedente.name()
        ) == 1;
    }

    @Override
    public boolean aggiornaStatoInAttesa(String codiceNeighbor, Integer idComunita, StatoNeighbor stato) {
        if (stato != StatoNeighbor.VERIFICATO && stato != StatoNeighbor.RIFIUTATO) {
            throw new IllegalArgumentException("Stato finale Neighbor non valido");
        }
        return jdbcTemplate.update(
            "UPDATE neighbor SET stato_neighbor = ? WHERE codice_neighbor = ? AND id_comunita = ? AND stato_neighbor = ?",
            stato.name(),
            codiceNeighbor,
            idComunita,
            StatoNeighbor.IN_ATTESA_DI_VERIFICA.name()
        ) == 1;
    }

    @Override
    public boolean disattiva(String codiceNeighbor, String motivoDisattivazione) {
        return jdbcTemplate.update(
            "UPDATE neighbor SET stato_neighbor = ?, motivo_disattivazione = ? WHERE codice_neighbor = ? AND stato_neighbor = ?",
            StatoNeighbor.DISATTIVATO.name(),
            motivoDisattivazione,
            codiceNeighbor,
            StatoNeighbor.VERIFICATO.name()
        ) == 1;
    }

    private Neighbor mappaNeighbor(ResultSet rs) throws SQLException {
        Neighbor neighbor = new Neighbor();
        neighbor.setIdUtente(rs.getInt("id_utente"));
        neighbor.setNome(rs.getString("nome"));
        neighbor.setCognome(rs.getString("cognome"));
        if (rs.getDate("data_nascita") != null) {
            neighbor.setDataNascita(rs.getDate("data_nascita").toLocalDate());
        }
        neighbor.setIndirizzo(rs.getString("indirizzo"));
        neighbor.setEmail(rs.getString("email"));
        neighbor.setPasswordHash(rs.getString("password_hash"));
        neighbor.setCodiceNeighbor(rs.getString("codice_neighbor"));
        neighbor.setStatoNeighbor(StatoNeighbor.valueOf(rs.getString("stato_neighbor")));
        neighbor.setTipoDocumento(rs.getString("tipo_documento"));
        neighbor.setCodiceDocumento(rs.getString("codice_documento"));
        neighbor.setImmagineDocumento(rs.getBytes("immagine_documento"));
        neighbor.setMotivoDisattivazione(rs.getString("motivo_disattivazione"));
        neighbor.setIdComunita(rs.getInt("id_comunita"));
        return neighbor;
    }
}
