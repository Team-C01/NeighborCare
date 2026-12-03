package it.unisa.neighborcare.integration;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import it.unisa.neighborcare.model.dao.BeneficiarioDAO;
import it.unisa.neighborcare.model.dao.ChatDAO;
import it.unisa.neighborcare.model.dao.ComunitaDAO;
import it.unisa.neighborcare.model.dao.CoordinatoreDAO;
import it.unisa.neighborcare.model.dao.MessaggioDAO;
import it.unisa.neighborcare.model.dao.NeighborDAO;
import it.unisa.neighborcare.model.dao.NotificaDAO;
import it.unisa.neighborcare.model.dao.RichiestaDAO;
import it.unisa.neighborcare.model.dao.UtenteRegistratoDAO;
import it.unisa.neighborcare.model.entity.Beneficiario;
import it.unisa.neighborcare.model.entity.Chat;
import it.unisa.neighborcare.model.entity.Comunita;
import it.unisa.neighborcare.model.entity.Coordinatore;
import it.unisa.neighborcare.model.entity.Messaggio;
import it.unisa.neighborcare.model.entity.Neighbor;
import it.unisa.neighborcare.model.entity.Notifica;
import it.unisa.neighborcare.model.entity.Richiesta;
import it.unisa.neighborcare.model.entity.StatoNeighbor;
import it.unisa.neighborcare.model.entity.StatoRichiesta;
import it.unisa.neighborcare.model.entity.TipoNotifica;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "management.health.db.enabled=true")
@AutoConfigureMockMvc
@EnabledIfSystemProperty(named = "neighborcare.integration.database", matches = "true")
class NeighborCareDatabaseIntegrationTest {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ComunitaDAO comunitaDAO;

    @Autowired
    private NeighborDAO neighborDAO;

    @Autowired
    private BeneficiarioDAO beneficiarioDAO;

    @Autowired
    private CoordinatoreDAO coordinatoreDAO;

    @Autowired
    private UtenteRegistratoDAO utenteRegistratoDAO;

    @Autowired
    private RichiestaDAO richiestaDAO;

    @Autowired
    private ChatDAO chatDAO;

    @Autowired
    private MessaggioDAO messaggioDAO;

    @Autowired
    private NotificaDAO notificaDAO;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @AfterEach
    void ripulisceFixtureSintetiche() {
        jdbcTemplate.update("""
                DELETE FROM notifica
                WHERE codice_notifica = ?
                   OR id_destinatario IN (
                       SELECT id_utente FROM utente_registrato
                       WHERE email IN (?, ?, ?, ?, ?, ?, ?, ?)
                   )
                """,
                "NOTIFICA-INTEGRATION",
                "neighbor-integration@example.test",
                "neighbor-second-integration@example.test",
                "neighbor-pending-integration@example.test",
                "beneficiary-integration@example.test",
                "duplicate-beneficiary-integration@example.test",
                "coordinator-integration@example.test",
                "second-coordinator-integration@example.test",
                "invalid-state-integration@example.test"
        );
        jdbcTemplate.update("""
                DELETE FROM messaggio
                WHERE id_chat IN (
                    SELECT chat.id_chat
                    FROM chat
                    JOIN richiesta ON richiesta.id_richiesta = chat.id_richiesta
                    WHERE richiesta.codice_richiesta IN (?, ?, ?, ?)
                )
                OR id_mittente IN (
                    SELECT id_utente FROM utente_registrato
                    WHERE email IN (?, ?, ?, ?, ?, ?, ?, ?)
                )
                """,
                "REQUEST-INTEGRATION",
                "REQUEST-DUPLICATE-CHAT-INTEGRATION",
                "REQUEST-REASSIGNMENT-INTEGRATION",
                "REQUEST-INVALID-TRANSITION-INTEGRATION",
                "neighbor-integration@example.test",
                "neighbor-second-integration@example.test",
                "neighbor-pending-integration@example.test",
                "beneficiary-integration@example.test",
                "duplicate-beneficiary-integration@example.test",
                "coordinator-integration@example.test",
                "second-coordinator-integration@example.test",
                "invalid-state-integration@example.test"
        );
        jdbcTemplate.update(
                "DELETE FROM richiesta WHERE codice_richiesta IN (?, ?, ?, ?)",
                "REQUEST-INTEGRATION",
                "REQUEST-DUPLICATE-CHAT-INTEGRATION",
                "REQUEST-REASSIGNMENT-INTEGRATION",
                "REQUEST-INVALID-TRANSITION-INTEGRATION"
        );
        jdbcTemplate.update("""
                DELETE FROM utente_registrato
                WHERE email IN (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                "neighbor-integration@example.test",
                "neighbor-second-integration@example.test",
                "neighbor-pending-integration@example.test",
                "beneficiary-integration@example.test",
                "duplicate-beneficiary-integration@example.test",
                "coordinator-integration@example.test",
                "second-coordinator-integration@example.test",
                "invalid-state-integration@example.test"
        );
        jdbcTemplate.update("""
                DELETE FROM comunita
                WHERE identificativo IN (?, ?, ?, ?, ?, ?, ?)
                """,
                "community-integration",
                "duplicate-chat-integration",
                "state-constraint-integration",
                "rollback-integration",
                "constraints-integration",
                "state-transition-reassignment",
                "state-transition-invalid"
        );
    }

    @Test
    void tfSetup03AndTfSetup04HealthAndDatabaseConnectionAreAvailable() throws Exception {
        assertEquals(1, jdbcTemplate.queryForObject("SELECT 1", Integer.class));

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void recuperaUtentiERuoliTramiteEmailEIdUtente() {
        int idComunita = comunitaDAO.inserisci(nuovaComunita("community-integration"));

        Neighbor neighbor = nuovoNeighbor(idComunita);
        int idNeighbor = neighborDAO.inserisci(neighbor);

        Beneficiario beneficiario = nuovoBeneficiario(idComunita);
        int idBeneficiario = beneficiarioDAO.inserisci(beneficiario);

        Coordinatore coordinatore = nuovoCoordinatore(idComunita);
        int idCoordinatore = coordinatoreDAO.inserisci(coordinatore);

        Neighbor neighborPersistito = neighborDAO.trovaPerIdUtente(idNeighbor).orElseThrow();
        assertEquals(
                idNeighbor,
                utenteRegistratoDAO.trovaPerEmail(neighbor.getEmail()).orElseThrow().getIdUtente()
        );
        assertEquals(idNeighbor, neighborPersistito.getIdUtente());
        assertEquals(idComunita, neighborPersistito.getIdComunita());
        assertEquals(StatoNeighbor.VERIFICATO, neighborPersistito.getStatoNeighbor());

        Beneficiario beneficiarioPersistito =
                beneficiarioDAO.trovaPerIdUtente(idBeneficiario).orElseThrow();
        assertEquals(
                idBeneficiario,
                utenteRegistratoDAO.trovaPerEmail(beneficiario.getEmail()).orElseThrow().getIdUtente()
        );
        assertEquals(idBeneficiario, beneficiarioPersistito.getIdUtente());
        assertEquals(idComunita, beneficiarioPersistito.getIdComunita());

        Coordinatore coordinatorePersistito =
                coordinatoreDAO.trovaPerIdUtente(idCoordinatore).orElseThrow();
        assertEquals(
                idCoordinatore,
                utenteRegistratoDAO.trovaPerEmail(coordinatore.getEmail()).orElseThrow().getIdUtente()
        );
        assertEquals(idCoordinatore, coordinatorePersistito.getIdUtente());
        assertEquals(idComunita, coordinatorePersistito.getIdComunita());

        assertTrue(neighborDAO.disattiva(neighbor.getCodiceNeighbor(), "Motivo sintetico"));
        assertEquals(
                StatoNeighbor.DISATTIVATO,
                neighborDAO.trovaPerIdUtente(idNeighbor).orElseThrow().getStatoNeighbor()
        );

        assertTrue(utenteRegistratoDAO.trovaPerEmail("missing-integration@example.test").isEmpty());
        assertTrue(neighborDAO.trovaPerIdUtente(-1).isEmpty());
        assertTrue(beneficiarioDAO.trovaPerIdUtente(-1).isEmpty());
        assertTrue(coordinatoreDAO.trovaPerIdUtente(-1).isEmpty());
    }

    @Test
    void persisteRuoliRichiestaChatMessaggioENotificaConRelazioniSintetiche() {
        Comunita comunita = nuovaComunita("community-integration");
        int idComunita = comunitaDAO.inserisci(comunita);

        Neighbor neighbor = nuovoNeighbor(idComunita);
        int idNeighbor = neighborDAO.inserisci(neighbor);

        Beneficiario beneficiario = nuovoBeneficiario(idComunita);
        int idBeneficiario = beneficiarioDAO.inserisci(beneficiario);

        Coordinatore coordinatore = nuovoCoordinatore(idComunita);
        int idCoordinatore = coordinatoreDAO.inserisci(coordinatore);

        Richiesta richiesta = nuovaRichiesta(idComunita, idBeneficiario);
        int idRichiesta = richiestaDAO.crea(richiesta);

        assertTrue(richiestaDAO.assegnaNeighbor(idRichiesta, idNeighbor));
        assertFalse(richiestaDAO.assegnaNeighbor(idRichiesta, idNeighbor));

        Richiesta persistita = richiestaDAO.trovaPerId(idRichiesta).orElseThrow();
        assertEquals(StatoRichiesta.ACCETTATA, persistita.getStato());
        assertEquals(idNeighbor, persistita.getIdNeighbor());
        assertEquals(
                LocalDateTime.of(2026, 12, 1, 10, 0),
                persistita.getInizioFasciaRitiro()
        );
        assertEquals(
                LocalDateTime.of(2026, 12, 1, 11, 0),
                persistita.getFineFasciaRitiro()
        );
        assertEquals(neighbor.getCodiceNeighbor(), neighborDAO.trovaPerCodice(neighbor.getCodiceNeighbor()).orElseThrow().getCodiceNeighbor());
        assertEquals(beneficiario.getCodiceBeneficiario(), beneficiarioDAO.trovaPerCodice(beneficiario.getCodiceBeneficiario()).orElseThrow().getCodiceBeneficiario());
        assertEquals(coordinatore.getCodiceCoordinatore(), coordinatoreDAO.trovaPerCodice(coordinatore.getCodiceCoordinatore()).orElseThrow().getCodiceCoordinatore());

        Chat chat = new Chat();
        chat.setIdRichiesta(idRichiesta);
        int idChat = chatDAO.crea(chat);
        assertEquals(idRichiesta, chatDAO.trovaPerRichiesta(idRichiesta).orElseThrow().getIdRichiesta());
        assertConstraintViolationInNewTransaction(() -> {
            Comunita comunitaDuplicata = nuovaComunita("duplicate-chat-integration");
            int idComunitaDuplicata = comunitaDAO.inserisci(comunitaDuplicata);
            Beneficiario beneficiarioDuplicato = nuovoBeneficiario(idComunitaDuplicata);
            beneficiarioDuplicato.setCodiceBeneficiario("BENEFICIARY-DUPLICATE-CHAT-INTEGRATION");
            beneficiarioDuplicato.setEmail("duplicate-beneficiary-integration@example.test");
            int idBeneficiarioDuplicato = beneficiarioDAO.inserisci(beneficiarioDuplicato);
            Richiesta richiestaDuplicata = nuovaRichiesta(idComunitaDuplicata, idBeneficiarioDuplicato);
            richiestaDuplicata.setCodiceRichiesta("REQUEST-DUPLICATE-CHAT-INTEGRATION");
            int idRichiestaDuplicata = richiestaDAO.crea(richiestaDuplicata);

            Chat primaChat = new Chat();
            primaChat.setIdRichiesta(idRichiestaDuplicata);
            chatDAO.crea(primaChat);
            Chat duplicata = new Chat();
            duplicata.setIdRichiesta(idRichiestaDuplicata);
            chatDAO.crea(duplicata);
        });

        Messaggio messaggio = new Messaggio();
        messaggio.setTesto("Messaggio sintetico di integrazione");
        messaggio.setDataOra(LocalDateTime.now());
        messaggio.setIdChat(idChat);
        messaggio.setIdMittente(idBeneficiario);
        int idMessaggio = messaggioDAO.inserisci(messaggio);
        assertNotNull(idMessaggio);
        assertEquals(1, messaggioDAO.trovaPerChat(idChat).size());

        Notifica notifica = new Notifica();
        notifica.setCodiceNotifica("NOTIFICA-INTEGRATION");
        notifica.setTitolo("Richiesta accettata");
        notifica.setTesto("Notifica sintetica di integrazione");
        notifica.setTipoNotifica(TipoNotifica.RICHIESTA_ACCETTATA);
        notifica.setDataOra(LocalDateTime.now());
        notifica.setIdDestinatario(idBeneficiario);
        int idNotifica = notificaDAO.inserisci(notifica);
        assertNotNull(idNotifica);
        assertEquals(1, notificaDAO.trovaPerDestinatario(idBeneficiario).size());
    }

    @Test
    void esoneraEConsenteLaRiassegnazioneDellaRichiesta() {
        int idComunita = comunitaDAO.inserisci(nuovaComunita("state-transition-reassignment"));

        Neighbor primoNeighbor = nuovoNeighbor(idComunita);
        primoNeighbor.setEmail("neighbor-integration@example.test");
        primoNeighbor.setCodiceNeighbor("NEIGHBOR-REASSIGNMENT-FIRST");
        int idPrimoNeighbor = neighborDAO.inserisci(primoNeighbor);

        Neighbor secondoNeighbor = nuovoNeighbor(idComunita);
        secondoNeighbor.setEmail("neighbor-second-integration@example.test");
        secondoNeighbor.setCodiceNeighbor("NEIGHBOR-REASSIGNMENT-SECOND");
        int idSecondoNeighbor = neighborDAO.inserisci(secondoNeighbor);

        Beneficiario beneficiario = nuovoBeneficiario(idComunita);
        beneficiario.setEmail("beneficiary-integration@example.test");
        beneficiario.setCodiceBeneficiario("BENEFICIARY-REASSIGNMENT");
        int idBeneficiario = beneficiarioDAO.inserisci(beneficiario);

        Richiesta richiesta = nuovaRichiesta(idComunita, idBeneficiario);
        richiesta.setCodiceRichiesta("REQUEST-REASSIGNMENT-INTEGRATION");
        int idRichiesta = richiestaDAO.crea(richiesta);

        assertTrue(richiestaDAO.assegnaNeighbor(idRichiesta, idPrimoNeighbor));
        assertTrue(richiestaDAO.aggiornaStato(idRichiesta, StatoRichiesta.IN_ATTESA));

        Richiesta esonerata = richiestaDAO.trovaPerId(idRichiesta).orElseThrow();
        assertEquals(StatoRichiesta.IN_ATTESA, esonerata.getStato());
        assertNull(esonerata.getIdNeighbor());

        assertTrue(richiestaDAO.assegnaNeighbor(idRichiesta, idSecondoNeighbor));
        Richiesta riassegnata = richiestaDAO.trovaPerId(idRichiesta).orElseThrow();
        assertEquals(StatoRichiesta.ACCETTATA, riassegnata.getStato());
        assertEquals(idSecondoNeighbor, riassegnata.getIdNeighbor());
    }

    @Test
    void rifiutaTransizioniIlleciteDiRichiestaENeighborSenzaModificareIRecord() {
        int idComunita = comunitaDAO.inserisci(nuovaComunita("state-transition-invalid"));

        Neighbor verificato = nuovoNeighbor(idComunita);
        verificato.setEmail("neighbor-integration@example.test");
        verificato.setCodiceNeighbor("NEIGHBOR-INVALID-VERIFIED");
        int idVerificato = neighborDAO.inserisci(verificato);

        Neighbor inAttesaDiVerifica = nuovoNeighbor(idComunita);
        inAttesaDiVerifica.setEmail("neighbor-pending-integration@example.test");
        inAttesaDiVerifica.setCodiceNeighbor("NEIGHBOR-INVALID-PENDING");
        inAttesaDiVerifica.setStatoNeighbor(StatoNeighbor.IN_ATTESA_DI_VERIFICA);
        neighborDAO.inserisci(inAttesaDiVerifica);

        Beneficiario beneficiario = nuovoBeneficiario(idComunita);
        beneficiario.setEmail("beneficiary-integration@example.test");
        beneficiario.setCodiceBeneficiario("BENEFICIARY-INVALID-TRANSITION");
        int idBeneficiario = beneficiarioDAO.inserisci(beneficiario);

        Richiesta richiesta = nuovaRichiesta(idComunita, idBeneficiario);
        richiesta.setCodiceRichiesta("REQUEST-INVALID-TRANSITION-INTEGRATION");
        int idRichiesta = richiestaDAO.crea(richiesta);
        assertTrue(richiestaDAO.assegnaNeighbor(idRichiesta, idVerificato));
        assertTrue(richiestaDAO.aggiornaStato(idRichiesta, StatoRichiesta.RITIRATA));
        assertTrue(richiestaDAO.aggiornaStato(idRichiesta, StatoRichiesta.CONSEGNATA));
        assertTrue(richiestaDAO.aggiornaStato(idRichiesta, StatoRichiesta.COMPLETATA));

        assertFalse(richiestaDAO.aggiornaStato(idRichiesta, StatoRichiesta.IN_ATTESA));
        Richiesta richiestaInvariata = richiestaDAO.trovaPerId(idRichiesta).orElseThrow();
        assertEquals(StatoRichiesta.COMPLETATA, richiestaInvariata.getStato());
        assertEquals(idVerificato, richiestaInvariata.getIdNeighbor());

        assertFalse(neighborDAO.aggiornaStato(
                verificato.getCodiceNeighbor(),
                StatoNeighbor.VERIFICATO
        ));
        assertFalse(neighborDAO.disattiva(
                inAttesaDiVerifica.getCodiceNeighbor(),
                "Motivo sintetico"
        ));
        assertEquals(
                StatoNeighbor.VERIFICATO,
                neighborDAO.trovaPerCodice(verificato.getCodiceNeighbor())
                        .orElseThrow()
                        .getStatoNeighbor()
        );
        assertEquals(
                StatoNeighbor.IN_ATTESA_DI_VERIFICA,
                neighborDAO.trovaPerCodice(inAttesaDiVerifica.getCodiceNeighbor())
                        .orElseThrow()
                        .getStatoNeighbor()
        );
    }

    @Test
    void applicaVincoliDiStatoUnicitaERollbackTransazionale() {
        assertConstraintViolationInNewTransaction(() -> {
            Comunita comunitaVincolo = nuovaComunita("state-constraint-integration");
            int idComunitaVincolo = comunitaDAO.inserisci(comunitaVincolo);

            jdbcTemplate.update("""
                    WITH utente AS (
                        INSERT INTO utente_registrato(nome, cognome, email, password_hash)
                        VALUES (?, ?, ?, ?)
                        RETURNING id_utente
                    )
                    INSERT INTO neighbor(id_utente, codice_neighbor, stato_neighbor, id_comunita)
                    SELECT id_utente, ?, ?, ?
                    FROM utente
                    """,
                    "Stato", "Invalido", "invalid-state-integration@example.test", "synthetic_hash",
                    "INVALID-STATE-INTEGRATION", "STATO_INESISTENTE", idComunitaVincolo
            );
        });

        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        assertThrows(RollbackFixtureException.class, () -> transaction.executeWithoutResult(status -> {
            Comunita comunita = nuovaComunita("rollback-integration");
            comunitaDAO.inserisci(comunita);
            throw new RollbackFixtureException();
        }));

        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM comunita WHERE identificativo = ?",
                Integer.class,
                "rollback-integration"
        ));

        assertConstraintViolationInNewTransaction(() -> {
            Comunita comunita = nuovaComunita("constraints-integration");
            int idComunita = comunitaDAO.inserisci(comunita);

            Coordinatore primo = nuovoCoordinatore(idComunita);
            coordinatoreDAO.inserisci(primo);
            Coordinatore secondo = nuovoCoordinatore(idComunita);
            secondo.setCodiceCoordinatore(primo.getCodiceCoordinatore() + 1);
            secondo.setEmail("second-coordinator-integration@example.test");
            coordinatoreDAO.inserisci(secondo);
        });
    }

    private void assertConstraintViolationInNewTransaction(Runnable operation) {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        assertThrows(DataIntegrityViolationException.class,
                () -> transaction.executeWithoutResult(status -> operation.run()));
    }

    private Comunita nuovaComunita(String identificativo) {
        Comunita comunita = new Comunita();
        comunita.setIdentificativo(identificativo);
        comunita.setNome("Comunita sintetica");
        return comunita;
    }

    private Neighbor nuovoNeighbor(int idComunita) {
        Neighbor neighbor = new Neighbor();
        neighbor.setNome("Neighbor");
        neighbor.setCognome("Sintetico");
        neighbor.setEmail("neighbor-integration@example.test");
        neighbor.setPasswordHash("synthetic_hash_neighbor");
        neighbor.setCodiceNeighbor("NEIGHBOR-INTEGRATION");
        neighbor.setStatoNeighbor(StatoNeighbor.VERIFICATO);
        neighbor.setTipoDocumento("Identita");
        neighbor.setCodiceDocumento("DOC-INTEGRATION");
        neighbor.setIdComunita(idComunita);
        return neighbor;
    }

    private Beneficiario nuovoBeneficiario(int idComunita) {
        Beneficiario beneficiario = new Beneficiario();
        beneficiario.setNome("Beneficiario");
        beneficiario.setCognome("Sintetico");
        beneficiario.setEmail("beneficiary-integration@example.test");
        beneficiario.setPasswordHash("synthetic_hash_beneficiary");
        beneficiario.setCodiceBeneficiario("BENEFICIARY-INTEGRATION");
        beneficiario.setIdComunita(idComunita);
        return beneficiario;
    }

    private Coordinatore nuovoCoordinatore(int idComunita) {
        Coordinatore coordinatore = new Coordinatore();
        coordinatore.setNome("Coordinatore");
        coordinatore.setCognome("Sintetico");
        coordinatore.setEmail("coordinator-integration@example.test");
        coordinatore.setPasswordHash("synthetic_hash_coordinator");
        coordinatore.setCodiceCoordinatore(9001);
        coordinatore.setIdComunita(idComunita);
        return coordinatore;
    }

    private Richiesta nuovaRichiesta(int idComunita, int idBeneficiario) {
        Richiesta richiesta = new Richiesta();
        richiesta.setCodiceRichiesta("REQUEST-INTEGRATION");
        richiesta.setTipologiaCommissione("Ritiro spesa");
        richiesta.setDescrizione("Commissione sintetica per test di integrazione");
        richiesta.setLuogoRitiro("Via Roma 20, Salerno");
        richiesta.setLuogoConsegna("Via Verdi 15, Salerno");
        richiesta.setInizioFasciaRitiro(LocalDateTime.of(2026, 12, 1, 10, 0));
        richiesta.setFineFasciaRitiro(LocalDateTime.of(2026, 12, 1, 11, 0));
        richiesta.setStato(StatoRichiesta.IN_ATTESA);
        richiesta.setIdComunita(idComunita);
        richiesta.setIdBeneficiario(idBeneficiario);
        return richiesta;
    }

    private static class RollbackFixtureException extends RuntimeException {
    }
}
