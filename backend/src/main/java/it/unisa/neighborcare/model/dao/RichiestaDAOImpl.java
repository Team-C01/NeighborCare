package it.unisa.neighborcare.model.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import it.unisa.neighborcare.model.entity.Richiesta;
import it.unisa.neighborcare.model.entity.StatoRichiesta;

@Repository
public class RichiestaDAOImpl implements RichiestaDAO {
    private final JdbcTemplate jdbcTemplate;

    public RichiestaDAOImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public int crea(Richiesta richiesta) {
        String sql = """
            INSERT INTO richiesta(codice_richiesta, tipologia_commissione, descrizione,
                inizio_fascia_consegna, fine_fascia_consegna, luogo_ritiro, luogo_consegna,
                data_ritiro, data_consegna, data_completamento, stato, id_comunita,
                id_beneficiario, id_neighbor)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id_richiesta"});
            ps.setString(1, richiesta.getCodiceRichiesta());
            ps.setString(2, richiesta.getTipologiaCommissione());
            ps.setString(3, richiesta.getDescrizione());
            ps.setObject(4, richiesta.getInizioFasciaConsegna());
            ps.setObject(5, richiesta.getFineFasciaConsegna());
            ps.setString(6, richiesta.getLuogoRitiro());
            ps.setString(7, richiesta.getLuogoConsegna());
            ps.setObject(8, richiesta.getDataRitiro());
            ps.setObject(9, richiesta.getDataConsegna());
            ps.setObject(10, richiesta.getDataCompletamento());
            ps.setString(11, richiesta.getStato() == null ? StatoRichiesta.IN_ATTESA.name() : richiesta.getStato().name());
            ps.setInt(12, richiesta.getIdComunita());
            ps.setInt(13, richiesta.getIdBeneficiario());
            ps.setObject(14, richiesta.getIdNeighbor());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("Impossibile ottenere id_richiesta generato");
        }
        richiesta.setIdRichiesta(key.intValue());
        return key.intValue();
    }

    @Override
    public Optional<Richiesta> trovaPerId(Integer idRichiesta) {
        return jdbcTemplate.query(
            "SELECT * FROM richiesta WHERE id_richiesta = ?",
            rs -> rs.next() ? Optional.of(mappaRichiesta(rs)) : Optional.empty(),
            idRichiesta
        );
    }

    @Override
    public Optional<Richiesta> trovaPerCodice(String codiceRichiesta) {
        return jdbcTemplate.query(
            "SELECT * FROM richiesta WHERE codice_richiesta = ?",
            rs -> rs.next() ? Optional.of(mappaRichiesta(rs)) : Optional.empty(),
            codiceRichiesta
        );
    }

    @Override
    public List<Richiesta> trovaPerBeneficiario(Integer idBeneficiario) {
        return jdbcTemplate.query(
            "SELECT * FROM richiesta WHERE id_beneficiario = ? ORDER BY data_creazione DESC",
            (rs, rowNum) -> mappaRichiesta(rs),
            idBeneficiario
        );
    }

    @Override
    public List<Richiesta> trovaInAttesaPerComunita(Integer idComunita) {
        return jdbcTemplate.query(
            "SELECT * FROM richiesta WHERE id_comunita = ? AND stato = ? ORDER BY data_creazione DESC",
            (rs, rowNum) -> mappaRichiesta(rs),
            idComunita,
            StatoRichiesta.IN_ATTESA.name()
        );
    }

    @Override
    public int contaPerPrefissoCodice(String prefissoCodice) {
        Integer conteggio = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM richiesta WHERE codice_richiesta LIKE ?",
            Integer.class,
            prefissoCodice + "%"
        );
        return conteggio == null ? 0 : conteggio;
    }

    @Override
    public boolean assegnaNeighbor(Integer idRichiesta, Integer idNeighbor) {
        return jdbcTemplate.update(
            "UPDATE richiesta SET id_neighbor = ?, stato = ? WHERE id_richiesta = ? AND stato = ? AND id_neighbor IS NULL",
            idNeighbor,
            StatoRichiesta.ACCETTATA.name(),
            idRichiesta,
            StatoRichiesta.IN_ATTESA.name()
        ) == 1;
    }

    @Override
    public boolean aggiornaStato(Integer idRichiesta, StatoRichiesta stato) {
        return switch (stato) {
            case IN_ATTESA -> aggiornaStatoDa(idRichiesta, stato, StatoRichiesta.ACCETTATA);
            case ACCETTATA -> aggiornaStatoDa(idRichiesta, stato, StatoRichiesta.IN_ATTESA);
            case RITIRATA -> aggiornaStatoDa(idRichiesta, stato, StatoRichiesta.ACCETTATA);
            case ANNULLATA -> aggiornaStatoDa(
                idRichiesta,
                stato,
                StatoRichiesta.IN_ATTESA,
                StatoRichiesta.ACCETTATA,
                StatoRichiesta.RITIRATA
            );
            case CONSEGNATA -> aggiornaStatoDa(idRichiesta, stato, StatoRichiesta.RITIRATA);
            case COMPLETATA -> aggiornaStatoDa(idRichiesta, stato, StatoRichiesta.CONSEGNATA);
        };
    }

    private boolean aggiornaStatoDa(
        Integer idRichiesta,
        StatoRichiesta stato,
        StatoRichiesta... statiPrecedenti
    ) {
        String parametriStati = String.join(", ", Collections.nCopies(statiPrecedenti.length, "?"));
        String assegnazioneNeighbor = stato == StatoRichiesta.IN_ATTESA ? ", id_neighbor = NULL" : "";
        String sql = "UPDATE richiesta SET stato = ?" + assegnazioneNeighbor
            + " WHERE id_richiesta = ? AND stato IN (" + parametriStati + ")";
        List<Object> parametri = new ArrayList<>(statiPrecedenti.length + 2);
        parametri.add(stato.name());
        parametri.add(idRichiesta);
        for (StatoRichiesta statoPrecedente : statiPrecedenti) {
            parametri.add(statoPrecedente.name());
        }
        return jdbcTemplate.update(sql, parametri.toArray()) == 1;
    }

    private Richiesta mappaRichiesta(ResultSet rs) throws SQLException {
        Richiesta richiesta = new Richiesta();
        richiesta.setIdRichiesta(rs.getInt("id_richiesta"));
        richiesta.setCodiceRichiesta(rs.getString("codice_richiesta"));
        richiesta.setTipologiaCommissione(rs.getString("tipologia_commissione"));
        richiesta.setDescrizione(rs.getString("descrizione"));
        richiesta.setInizioFasciaConsegna(localDateTime(rs, "inizio_fascia_consegna"));
        richiesta.setFineFasciaConsegna(localDateTime(rs, "fine_fascia_consegna"));
        richiesta.setLuogoRitiro(rs.getString("luogo_ritiro"));
        richiesta.setLuogoConsegna(rs.getString("luogo_consegna"));
        richiesta.setDataRitiro(localDateTime(rs, "data_ritiro"));
        richiesta.setDataConsegna(localDateTime(rs, "data_consegna"));
        richiesta.setDataCompletamento(localDateTime(rs, "data_completamento"));
        richiesta.setDataCreazione(localDateTime(rs, "data_creazione"));
        richiesta.setStato(StatoRichiesta.valueOf(rs.getString("stato")));
        richiesta.setIdComunita(rs.getInt("id_comunita"));
        richiesta.setIdBeneficiario(rs.getInt("id_beneficiario"));
        if (rs.getObject("id_neighbor") != null) {
            richiesta.setIdNeighbor(rs.getInt("id_neighbor"));
        }
        return richiesta;
    }

    private java.time.LocalDateTime localDateTime(ResultSet rs, String column) throws SQLException {
        java.sql.Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toLocalDateTime();
    }
}
