package it.unisa.neighborcare.integration.gestione_notifiche;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import it.unisa.neighborcare.model.entity.Notifica;
import it.unisa.neighborcare.model.entity.TipoNotifica;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.EsitoInvioNotifica;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.NotificaService;

@SpringBootTest(properties = "management.health.db.enabled=true")
@AutoConfigureMockMvc
@EnabledIfSystemProperty(named = "neighborcare.integration.database", matches = "true")
class NotificaServiceIntegrationTest {
    private static final String EMAIL_PRIMO_DESTINATARIO = "notifica-primo@example.test";
    private static final String EMAIL_SECONDO_DESTINATARIO = "notifica-secondo@example.test";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private NotificaService notificaService;

    @Autowired
    private MockMvc mockMvc;

    @AfterEach
    void rimuoveFixtureSintetiche() {
        jdbcTemplate.update(
            """
                DELETE FROM notifica
                WHERE id_destinatario IN (
                    SELECT id_utente FROM utente_registrato WHERE email IN (?, ?)
                )
                """,
            EMAIL_PRIMO_DESTINATARIO,
            EMAIL_SECONDO_DESTINATARIO
        );
        jdbcTemplate.update(
            "DELETE FROM utente_registrato WHERE email IN (?, ?)",
            EMAIL_PRIMO_DESTINATARIO,
            EMAIL_SECONDO_DESTINATARIO
        );
    }

    @Test
    void persisteEOrdinaNotificheIsolandolePerDestinatario() {
        Integer primoDestinatario = creaUtente(EMAIL_PRIMO_DESTINATARIO);
        Integer secondoDestinatario = creaUtente(EMAIL_SECONDO_DESTINATARIO);
        LocalDateTime primaData = LocalDateTime.of(2026, 11, 1, 10, 0);
        LocalDateTime secondaData = primaData.plusHours(1);

        assertEquals(
            EsitoInvioNotifica.CREATA,
            notificaService.creaNotifica(
                notifica("notifica-integration-prima", primoDestinatario, primaData)
            )
        );
        assertEquals(
            EsitoInvioNotifica.CREATA,
            notificaService.creaNotifica(
                notifica("notifica-integration-seconda", primoDestinatario, secondaData)
            )
        );
        assertEquals(
            EsitoInvioNotifica.CREATA,
            notificaService.creaNotifica(
                notifica("notifica-integration-altra", secondoDestinatario, primaData)
            )
        );

        List<Notifica> notifichePrimoDestinatario =
            notificaService.trovaPerDestinatario(primoDestinatario);
        assertEquals(
            List.of("notifica-integration-seconda", "notifica-integration-prima"),
            notifichePrimoDestinatario.stream().map(Notifica::getCodiceNotifica).toList()
        );
        assertEquals(
            List.of("notifica-integration-altra"),
            notificaService.trovaPerDestinatario(secondoDestinatario)
                .stream().map(Notifica::getCodiceNotifica).toList()
        );
    }

    @Test
    void persisteTuttiITipiPrevistiDalModello() {
        Integer destinatario = creaUtente(EMAIL_PRIMO_DESTINATARIO);
        LocalDateTime dataOra = LocalDateTime.of(2026, 11, 1, 10, 0);

        for (TipoNotifica tipoNotifica : TipoNotifica.values()) {
            assertEquals(
                EsitoInvioNotifica.CREATA,
                notificaService.creaNotifica(
                    notifica("notifica-integration-tipo-" + tipoNotifica, destinatario, dataOra, tipoNotifica)
                )
            );
        }

        assertEquals(
            EnumSet.allOf(TipoNotifica.class),
            EnumSet.copyOf(
                notificaService.trovaPerDestinatario(destinatario).stream()
                    .map(Notifica::getTipoNotifica)
                    .toList()
            )
        );
    }

    @Test
    void endpointRichiedeAutenticazione() throws Exception {
        mockMvc.perform(get("/api/notifiche"))
            .andExpect(status().isUnauthorized());
    }

    private Integer creaUtente(String email) {
        return jdbcTemplate.queryForObject(
            """
                INSERT INTO utente_registrato (nome, cognome, email, password_hash)
                VALUES ('Test', 'Notifica', ?, 'hash-sintetico')
                RETURNING id_utente
                """,
            Integer.class,
            email
        );
    }

    private static Notifica notifica(String codice, Integer destinatario, LocalDateTime dataOra) {
        return notifica(codice, destinatario, dataOra, TipoNotifica.MESSAGGIO_RICEVUTO);
    }

    private static Notifica notifica(
        String codice,
        Integer destinatario,
        LocalDateTime dataOra,
        TipoNotifica tipoNotifica
    ) {
        Notifica notifica = new Notifica();
        notifica.setCodiceNotifica(codice);
        notifica.setTitolo("Avviso sintetico");
        notifica.setTesto("Contenuto sintetico");
        notifica.setTipoNotifica(tipoNotifica);
        notifica.setIdDestinatario(destinatario);
        notifica.setDataOra(dataOra);
        return notifica;
    }
}
