package it.unisa.neighborcare.integration;

import it.unisa.neighborcare.model.dao.BeneficiarioDAO;
import it.unisa.neighborcare.model.dao.ComunitaDAO;
import it.unisa.neighborcare.model.dao.CoordinatoreDAO;
import it.unisa.neighborcare.model.dao.NeighborDAO;
import it.unisa.neighborcare.model.dao.RichiestaDAO;
import it.unisa.neighborcare.model.dao.UtenteRegistratoDAO;
import it.unisa.neighborcare.model.entity.Beneficiario;
import it.unisa.neighborcare.model.entity.Comunita;
import it.unisa.neighborcare.model.entity.ComunitaConCoordinatore;
import it.unisa.neighborcare.model.entity.Coordinatore;
import it.unisa.neighborcare.model.entity.Neighbor;
import it.unisa.neighborcare.model.entity.Richiesta;
import it.unisa.neighborcare.model.entity.StatoNeighbor;
import it.unisa.neighborcare.model.entity.StatoRichiesta;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.AutorizzazioneService;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.RuoloUtente;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.UtenteAutenticato;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "management.health.db.enabled=true"
)
@org.junit.jupiter.api.condition.EnabledIfSystemProperty(
        named = "neighborcare.integration.database",
        matches = "true"
)
class AutenticazioneIntegrationTest {
    private static final String PASSWORD = "Password-sintetica-2026!";
    private static final String CSRF_HEADER = "X-XSRF-TOKEN";
    private static final String CSRF_COOKIE = "XSRF-TOKEN";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ComunitaDAO comunitaDAO;

    @Autowired
    private NeighborDAO neighborDAO;

    @Autowired
    private UtenteRegistratoDAO utenteRegistratoDAO;

    @Autowired
    private BeneficiarioDAO beneficiarioDAO;

    @Autowired
    private CoordinatoreDAO coordinatoreDAO;

    @Autowired
    private RichiestaDAO richiestaDAO;

    @Autowired
    private AutorizzazioneService autorizzazioneService;

    @MockitoSpyBean
    private PasswordEncoder passwordEncoderBean;

    @Value("${local.server.port}")
    private int port;

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private String suffisso;
    private String comunitaPrincipale;
    private String comunitaSecondaria;
    private String emailBeneficiario;
    private String emailBeneficiarioEstraneo;
    private String emailNeighbor;
    private String emailNeighborInAttesa;
    private String emailCoordinatore;
    private String emailCoordinatoreEstraneo;
    private int idComunitaPrincipale;
    private int idComunitaSecondaria;
    private int idBeneficiario;
    private int idBeneficiarioEstraneo;
    private int idNeighbor;
    private int idNeighborInAttesa;
    private int idCoordinatore;
    private int idCoordinatoreEstraneo;
    private int idRichiesta;
    private String codiceNeighbor;

    @BeforeEach
    void creaFixtureSintetiche() {
        suffisso = UUID.randomUUID().toString().replace("-", "");
        comunitaPrincipale = "auth-main-" + suffisso;
        comunitaSecondaria = "auth-other-" + suffisso;
        emailBeneficiario = "beneficiary-" + suffisso + "@example.test";
        emailBeneficiarioEstraneo = "beneficiary-other-" + suffisso + "@example.test";
        emailNeighbor = "neighbor-" + suffisso + "@example.test";
        emailNeighborInAttesa = "neighbor-pending-" + suffisso + "@example.test";
        emailCoordinatore = "coordinator-" + suffisso + "@example.test";
        emailCoordinatoreEstraneo = "coordinator-other-" + suffisso + "@example.test";
        codiceNeighbor = "NEIGHBOR-" + suffisso;

        idComunitaPrincipale = comunitaDAO.inserisci(nuovaComunita(comunitaPrincipale));
        idComunitaSecondaria = comunitaDAO.inserisci(nuovaComunita(comunitaSecondaria));

        Beneficiario beneficiario = nuovoBeneficiario(emailBeneficiario, idComunitaPrincipale);
        beneficiario.setCodiceBeneficiario("BENEFICIARY-" + suffisso);
        idBeneficiario = beneficiarioDAO.inserisci(beneficiario);

        Beneficiario beneficiarioEstraneo =
                nuovoBeneficiario(emailBeneficiarioEstraneo, idComunitaSecondaria);
        beneficiarioEstraneo.setCodiceBeneficiario("BENEFICIARY-OTHER-" + suffisso);
        idBeneficiarioEstraneo = beneficiarioDAO.inserisci(beneficiarioEstraneo);

        Neighbor neighbor = nuovoNeighbor(
                emailNeighbor, codiceNeighbor, idComunitaPrincipale, StatoNeighbor.VERIFICATO
        );
        idNeighbor = neighborDAO.inserisci(neighbor);

        Neighbor neighborInAttesa = nuovoNeighbor(
                emailNeighborInAttesa,
                "NEIGHBOR-PENDING-" + suffisso,
                idComunitaPrincipale,
                StatoNeighbor.IN_ATTESA_DI_VERIFICA
        );
        idNeighborInAttesa = neighborDAO.inserisci(neighborInAttesa);

        Coordinatore coordinatore = nuovoCoordinatore(emailCoordinatore, idComunitaPrincipale);
        idCoordinatore = coordinatoreDAO.inserisci(coordinatore);

        Coordinatore coordinatoreEstraneo =
                nuovoCoordinatore(emailCoordinatoreEstraneo, idComunitaSecondaria);
        idCoordinatoreEstraneo = coordinatoreDAO.inserisci(coordinatoreEstraneo);

        Richiesta richiesta = new Richiesta();
        richiesta.setCodiceRichiesta("AUTH-REQUEST-" + suffisso);
        richiesta.setTipologiaCommissione("Ritiro spesa");
        richiesta.setDescrizione("Richiesta sintetica per test di autorizzazione");
        richiesta.setLuogoRitiro("Via Sintetica 1");
        richiesta.setLuogoConsegna("Via Sintetica 2");
        richiesta.setStato(StatoRichiesta.IN_ATTESA);
        richiesta.setIdComunita(idComunitaPrincipale);
        richiesta.setIdBeneficiario(idBeneficiario);
        idRichiesta = richiestaDAO.crea(richiesta);
        assertTrue(richiestaDAO.assegnaNeighbor(idRichiesta, idNeighbor));
    }

    @Test
    @DisplayName("Issue #112: la registrazione rifiuta email duplicate senza scritture parziali")
    void registrazioneBeneficiarioRifiutaEmailDuplicateCaseInsensitiveInModoAtomico()
            throws Exception {
        String email = "registration-" + suffisso + "@example.test";
        String csrf = tokenCsrf();
        String body = """
                {
                  "nome": "Èlia Maria",
                  "cognome": "Della Válle",
                  "dataNascita": "1990-01-01",
                  "indirizzo": "Via Roma 12 Salerno",
                  "email": "%s",
                  "password": "Sicura-2026!",
                  "idComunita": %d
                }
                """.formatted(email, idComunitaPrincipale);

        try {
            HttpResponse<String> primaRegistrazione =
                    richiesta("POST", "/api/auth/registrazione", body, null, csrf);
            assertTrue(
                    primaRegistrazione.statusCode() >= 200
                            && primaRegistrazione.statusCode() < 300,
                    "La registrazione valida deve riuscire: " + primaRegistrazione.body()
            );
            assertEquals(1, conteggioUtentiConEmail(email));
            assertEquals(1, conteggioBeneficiariConEmail(email));

            String emailConCapitalizzazioneDiversa = email.toUpperCase(java.util.Locale.ROOT);
            String bodyDuplicato = body.replace(email, emailConCapitalizzazioneDiversa);
            HttpResponse<String> duplicato = richiesta(
                    "POST", "/api/auth/registrazione", bodyDuplicato, null, csrf
            );

            assertTrue(
                    duplicato.statusCode() >= 400 && duplicato.statusCode() < 500,
                    "L'email duplicata senza distinzione di maiuscole/minuscole deve essere "
                            + "rifiutata come input non valido: " + duplicato.statusCode()
            );
            assertEquals(1, conteggioUtentiConEmail(email));
            assertEquals(1, conteggioBeneficiariConEmail(email));
        } finally {
            jdbcTemplate.update(
                    "DELETE FROM utente_registrato WHERE lower(email) = lower(?)",
                    email
            );
        }
    }

    @Test
    @DisplayName("La registrazione applica età minima, comunità selezionata e codice completo")
    void registrazioneRispettaEtaComunitaECodiceBeneficiario() throws Exception {
        String emailMaggiorenne = "registration-age-valid-" + suffisso + "@example.test";
        String emailMinorenne = "registration-age-invalid-" + suffisso + "@example.test";
        String csrf = tokenCsrf();
        LocalDate dataRiferimento = LocalDate.now();
        LocalDate dataNascitaMaggiorenne = dataRiferimento.minusYears(20);
        LocalDate dataNascitaMinorenne = dataRiferimento.minusYears(17);

        try {
            HttpResponse<String> maggiorenne = inviaRegistrazione(
                    csrf,
                    "dataNascita",
                    dataNascitaMaggiorenne.toString(),
                    emailMaggiorenne
            );
            assertTrue(
                    maggiorenne.statusCode() >= 200 && maggiorenne.statusCode() < 300,
                    "La registrazione del maggiorenne deve riuscire; status="
                            + maggiorenne.statusCode() + ", body=" + maggiorenne.body()
            );
            assertEquals(
                    1,
                    conteggioUtentiConEmail(emailMaggiorenne),
                    "L'utente maggiorenne deve essere persistito"
            );
            assertEquals(
                    dataNascitaMaggiorenne,
                    jdbcTemplate.queryForObject(
                            "SELECT data_nascita FROM utente_registrato WHERE email = ?",
                            LocalDate.class,
                            emailMaggiorenne
                    ),
                    "La data di nascita inviata per il maggiorenne deve essere persistita"
            );
            assertEquals(
                    1,
                    conteggioBeneficiariConEmail(emailMaggiorenne),
                    "Il Beneficiario maggiorenne deve essere persistito"
            );

            Integer idUtente = jdbcTemplate.queryForObject(
                    "SELECT id_utente FROM utente_registrato WHERE email = ?",
                    Integer.class,
                    emailMaggiorenne
            );
            assertNotNull(idUtente, "L'ID utente maggiorenne deve essere recuperabile dal database");
            String codiceBeneficiario = jdbcTemplate.queryForObject(
                    "SELECT codice_beneficiario FROM beneficiario WHERE id_utente = ?",
                    String.class,
                    idUtente
            );
            assertNotNull(
                    codiceBeneficiario,
                    "Il codice Beneficiario persistito deve essere recuperabile per l'ID utente "
                            + idUtente
            );
            Integer idComunita = jdbcTemplate.queryForObject(
                    "SELECT id_comunita FROM beneficiario WHERE id_utente = ?",
                    Integer.class,
                    idUtente
            );
            assertNotNull(
                    idComunita,
                    "L'ID della comunità associata deve essere recuperabile per l'ID utente "
                            + idUtente
            );
            Coordinatore coordinatorePersistito = coordinatoreDAO
                    .trovaPerIdUtente(idCoordinatore)
                    .orElseThrow(() -> new AssertionError(
                            "La fixture deve avere un Coordinatore persistito per la comunità "
                                    + idComunitaPrincipale
                    ));
            assertEquals(
                    idComunitaPrincipale,
                    coordinatorePersistito.getIdComunita(),
                    "Il Coordinatore della fixture deve appartenere alla comunità selezionata"
            );
            assertTrue(
                    codiceBeneficiario.contains(idUtente.toString()),
                    "Il codice Beneficiario persistito deve contenere l'ID utente completo "
                            + idUtente + "; codice=" + codiceBeneficiario
            );
            assertEquals(
                    idComunitaPrincipale,
                    idComunita,
                    "Il Beneficiario deve essere associato alla comunità selezionata "
                            + idComunitaPrincipale + "; comunità persistita=" + idComunita
            );

            HttpResponse<String> minorenne = inviaRegistrazione(
                    csrf,
                    "dataNascita",
                    dataNascitaMinorenne.toString(),
                    emailMinorenne
            );
            assertTrue(
                    minorenne.statusCode() >= 400 && minorenne.statusCode() < 500,
                    "La registrazione della minorenne deve essere rifiutata; status="
                            + minorenne.statusCode() + ", body=" + minorenne.body()
            );
            assertEquals(
                    0,
                    conteggioUtentiConEmail(emailMinorenne),
                    "La richiesta rifiutata non deve creare un utente minorenne"
            );
            assertEquals(
                    0,
                    conteggioBeneficiariConEmail(emailMinorenne),
                    "La richiesta rifiutata non deve creare un Beneficiario minorenne"
            );
        } finally {
            jdbcTemplate.update(
                    "DELETE FROM utente_registrato WHERE email IN (?, ?)",
                    emailMaggiorenne,
                    emailMinorenne
            );
        }
    }

    @Test
    @DisplayName("Issue #112: la registrazione rispetta i limiti inclusivi dei campi")
    void registrazioneBeneficiarioRispettaLimitiMinimiEMassimi()
            throws Exception {
        String csrf = tokenCsrf();
        String[][] casiValidi = {
                {"nome", "Al"},
                {"nome", "A".repeat(50)},
                {"cognome", "Li"},
                {"cognome", "L".repeat(50)},
                {"indirizzo", "Via1"},
                {"indirizzo", "V".repeat(100)},
                {"indirizzo", "Via Roma 26, Salerno"},
                {"indirizzo", "Zona San Carlo 41/B, Frosinone"},
                {"email", "a@b.co"},
                {"email", "nome.cognome+tag@dominio.it"},
                {"email", "mario_rossi@sub-dominio.it"},
                {"email", "mario-rossi@dominio.it"},
                {"email", "a".repeat(64) + "@" + "b".repeat(30) + ".test"},
                {"password", "Aa1!xxxx"},
                {"password", "Aa1!".repeat(15)},
                {"password", "Aa1! \"#$%&'()*+,-./:;<=>?@[\\]^_`{|}~"},
                {"password", "Aa1! con spazio"}
        };
        String[][] casiNonValidi = {
                {"nome", ""},
                {"nome", "A"},
                {"nome", "A".repeat(51)},
                {"cognome", ""},
                {"cognome", "L"},
                {"cognome", "L".repeat(51)},
                {"dataNascita", ""},
                {"indirizzo", ""},
                {"indirizzo", "Via"},
                {"indirizzo", "V".repeat(101)},
                {"indirizzo", "Via Roma 26 @ Salerno"},
                {"dataNascita", "1899-12-31"},
                {"email", ""},
                {"email", "a@b.c"},
                {"email", "a@b.c1"},
                {"email", "a..b@dominio.it"},
                {"email", "a@@dominio.it"},
                {"email", "a@dominio.it@altro.it"},
                {"email", "a@-dominio.it"},
                {"email", "a@dominio-.it"},
                {"email", "a@dominio"},
                {"email", "a@dominio.c"},
                {"email", "@dominio.it"},
                {"email", "a@.it"},
                {"email", "a@dominio..it"},
                {"email", ".a@dominio.it"},
                {"email", "a.@dominio.it"},
                {"email", "a$b@dominio.it"},
                {"email", "éa@dominio.it"},
                {"email", "a@dominio!.it"},
                {"email", "a@dominioé.it"},
                {"email", "a".repeat(64) + "@" + "b".repeat(31) + ".test"},
                {"password", ""},
                {"password", "Aa1!xxx"},
                {"password", "Aa1!".repeat(15) + "x"},
                {"password", "Aa1!".repeat(18)},
                {"password", "Aa1!".repeat(25)},
                {"password", "Aa1!abcé"}
        };
        java.util.List<String> emailDaEliminare = new java.util.ArrayList<>();

        try {
            int indice = 0;
            for (String[] caso : casiValidi) {
                String email = caso[0].equals("email")
                        ? caso[1]
                        : "registration-boundary-" + suffisso + "-" + indice
                                + "@example.test";
                emailDaEliminare.add(email);
                HttpResponse<String> response = inviaRegistrazione(
                        csrf, caso[0], caso[1], email
                );

                assertTrue(
                        response.statusCode() >= 200 && response.statusCode() < 300,
                        "Il valore valido del campo " + caso[0]
                                + " deve essere accettato: " + response.body()
                );
                assertEquals(1, conteggioUtentiConEmail(email));
                assertEquals(1, conteggioBeneficiariConEmail(email));
                if (caso[0].equals("password")) {
                    String hash = Objects.requireNonNull(jdbcTemplate.queryForObject(
                            "SELECT password_hash FROM utente_registrato WHERE email = ?",
                            String.class,
                            email
                    ));
                    assertTrue(hash.startsWith("$2"));
                    assertTrue(passwordEncoder.matches(caso[1], hash));
                }
                indice++;
            }

            indice = 0;
            for (String[] caso : casiNonValidi) {
                String email = caso[0].equals("email")
                        ? caso[1]
                        : "registration-invalid-" + suffisso + "-" + indice + "@example.test";
                emailDaEliminare.add(email);
                HttpResponse<String> response = inviaRegistrazione(
                        csrf, caso[0], caso[1], email
                );

                assertTrue(
                        response.statusCode() >= 400 && response.statusCode() < 500,
                        "Il valore non valido del campo " + caso[0]
                                + " deve essere rifiutato, status: " + response.statusCode()
                );
                assertEquals(0, conteggioUtentiConEmail(email));
                assertEquals(0, conteggioBeneficiariConEmail(email));
                indice++;
            }
        } finally {
            for (String email : emailDaEliminare) {
                jdbcTemplate.update(
                        "DELETE FROM utente_registrato WHERE lower(email) = lower(?)",
                        email
                );
            }
        }
    }

    @Test
    @DisplayName("La registrazione rifiuta i campi obbligatori nulli senza persistenza parziale")
    void registrazioneRifiutaCampiObbligatoriNulliSenzaScritture() throws Exception {
        String csrf = tokenCsrf();
        String[] campiObbligatori = {
                "nome", "cognome", "dataNascita", "indirizzo", "email", "password"
        };
        java.util.List<String> emailUnivoche = new java.util.ArrayList<>();

        try {
            HttpResponse<String> datiNulli = richiesta(
                    "POST", "/api/auth/registrazione", "null", null, csrf
            );
            assertTrue(datiNulli.statusCode() >= 400 && datiNulli.statusCode() < 500);

            for (String campo : campiObbligatori) {
                String email = "registration-null-" + campo + "-" + suffisso + "@example.test";
                emailUnivoche.add(email);
                HttpResponse<String> response = richiesta(
                        "POST",
                        "/api/auth/registrazione",
                        bodyRegistrazioneConCampoNullo(campo, email, idComunitaPrincipale),
                        null,
                        csrf
                );

                assertTrue(
                        response.statusCode() >= 400 && response.statusCode() < 500,
                        "Il campo " + campo + " nullo deve essere rifiutato"
                );
                if (!campo.equals("email")) {
                    assertEquals(0, conteggioUtentiConEmail(email));
                    assertEquals(0, conteggioBeneficiariConEmail(email));
                }
            }

            String emailComunitaNonValida = "null-community-" + suffisso + "@example.test";
            HttpResponse<String> comunitaNulla = richiesta(
                    "POST",
                    "/api/auth/registrazione",
                    bodyRegistrazioneConCampoNullo(
                            "idComunita", emailComunitaNonValida, null
                    ),
                    null,
                    csrf
            );
            assertTrue(comunitaNulla.statusCode() >= 400 && comunitaNulla.statusCode() < 500);
            assertEquals(0, conteggioUtentiConEmail(emailComunitaNonValida));
            assertEquals(0, conteggioBeneficiariConEmail(emailComunitaNonValida));

            String emailComunitaInesistente = "missing-community-" + suffisso
                    + "@example.test";
            HttpResponse<String> comunitaInesistente = richiesta(
                    "POST",
                    "/api/auth/registrazione",
                    bodyRegistrazioneConCampoNullo(
                            "idComunita", emailComunitaInesistente, -1
                    ),
                    null,
                    csrf
            );
            assertTrue(
                    comunitaInesistente.statusCode() >= 400
                            && comunitaInesistente.statusCode() < 500
            );
            assertEquals(0, conteggioUtentiConEmail(emailComunitaInesistente));
            assertEquals(0, conteggioBeneficiariConEmail(emailComunitaInesistente));

            int idComunitaSenzaCoordinatore = comunitaDAO.inserisci(
                    nuovaComunita("auth-no-coordinator-" + suffisso)
            );
            String emailSenzaCoordinatore = "no-coordinator-" + suffisso + "@example.test";
            HttpResponse<String> senzaCoordinatore = richiesta(
                    "POST",
                    "/api/auth/registrazione",
                    bodyRegistrazioneConCampoNullo(
                            null, emailSenzaCoordinatore, idComunitaSenzaCoordinatore
                    ),
                    null,
                    csrf
            );
            assertTrue(
                    senzaCoordinatore.statusCode() >= 400
                            && senzaCoordinatore.statusCode() < 500
            );
            assertEquals(0, conteggioUtentiConEmail(emailSenzaCoordinatore));
            assertEquals(0, conteggioBeneficiariConEmail(emailSenzaCoordinatore));
        } finally {
            for (String email : emailUnivoche) {
                jdbcTemplate.update(
                        "DELETE FROM utente_registrato WHERE lower(email) = lower(?)",
                        email
                );
            }
            jdbcTemplate.update(
                    "DELETE FROM utente_registrato WHERE email IN (?, ?, ?, ?)",
                    "null-comunita-" + suffisso + "@example.test",
                    "null-community-" + suffisso + "@example.test",
                    "missing-community-" + suffisso + "@example.test",
                    "no-coordinator-" + suffisso + "@example.test"
            );
            jdbcTemplate.update(
                    "DELETE FROM comunita WHERE identificativo = ?",
                    "auth-no-coordinator-" + suffisso
            );
        }
    }

    @Test
    @DisplayName("La ricerca DAO restituisce comunità mappate entro il limite previsto")
    void ricercaComunitaMappaRisultatiEscapaTerminiEVincolaIlLimite() {
        String termineUnivoco = "ricerca-" + suffisso;
        List<String> identificativi = new ArrayList<>();
        List<String> emailCoordinatori = new ArrayList<>();

        assertTrue(comunitaDAO.cercaPerParole(List.of()).isEmpty());
        assertTrue(comunitaDAO.cercaPerParole(List.of("inesistente-" + suffisso)).isEmpty());

        try {
            for (int indice = 0; indice < 21; indice++) {
                String identificativo = "search-" + suffisso + "-" + indice;
                String nome = termineUnivoco + " ordinata " + indice;
                String email = "search-coordinator-" + suffisso + "-" + indice
                        + "@example.test";
                identificativi.add(identificativo);
                emailCoordinatori.add(email);
                Comunita comunita = nuovaComunita(identificativo);
                comunita.setNome(nome);
                int idComunita = comunitaDAO.inserisci(comunita);
                Coordinatore coordinatore = nuovoCoordinatore(email, idComunita);
                coordinatoreDAO.inserisci(coordinatore);
            }

            List<ComunitaConCoordinatore> risultatiUnaParola =
                    comunitaDAO.cercaPerParole(List.of(termineUnivoco));
            List<ComunitaConCoordinatore> risultatiPiuParole =
                    comunitaDAO.cercaPerParole(List.of(termineUnivoco, "ordinata"));
            assertEquals(20, risultatiUnaParola.size());
            assertEquals(20, risultatiPiuParole.size());
            assertTrue(risultatiPiuParole.stream().allMatch(
                    risultato -> risultato.nome().startsWith(termineUnivoco)
                            && risultato.nomeCoordinatore().equals("Coordinatore")
                            && risultato.cognomeCoordinatore().equals("Sintetico")
            ));
            List<String> nomiRisultati = risultatiPiuParole.stream()
                    .map(ComunitaConCoordinatore::nome)
                    .toList();
            assertEquals(
                    nomiRisultati.stream().sorted().toList(),
                    nomiRisultati
            );

            String identificativoSpeciale = "search-special-" + suffisso;
            String nomeSpeciale = "literal%_! " + suffisso;
            String emailSpeciale = "search-special-coordinator-" + suffisso + "@example.test";
            Comunita comunitaSpeciale = nuovaComunita(identificativoSpeciale);
            comunitaSpeciale.setNome(nomeSpeciale);
            int idComunitaSpeciale = comunitaDAO.inserisci(comunitaSpeciale);
            coordinatoreDAO.inserisci(nuovoCoordinatore(emailSpeciale, idComunitaSpeciale));
            identificativi.add(identificativoSpeciale);
            emailCoordinatori.add(emailSpeciale);

            List<ComunitaConCoordinatore> risultatiSpeciali =
                    comunitaDAO.cercaPerParole(List.of("literal%_!", suffisso));
            assertEquals(
                    List.of(new ComunitaConCoordinatore(
                            idComunitaSpeciale,
                            nomeSpeciale,
                            "Coordinatore",
                            "Sintetico"
                    )),
                    risultatiSpeciali
            );
        } finally {
            for (String email : emailCoordinatori) {
                jdbcTemplate.update(
                        "DELETE FROM utente_registrato WHERE email = ?",
                        email
                );
            }
            for (String identificativo : identificativi) {
                jdbcTemplate.update(
                        "DELETE FROM comunita WHERE identificativo = ?",
                        identificativo
                );
            }
        }
    }

    @Test
    @DisplayName("La ricerca DAO restituisce e mappa tutti i Neighbor corrispondenti")
    void ricercaNeighborMappaRisultatiEListaCompleta() {
        String termineUnivoco = "neighbor-search-" + suffisso;
        String emailPrimo = termineUnivoco + "-primo@example.test";
        String emailSecondo = termineUnivoco + "-secondo@example.test";

        assertTrue(utenteRegistratoDAO.cercaNeighborPerNome(termineUnivoco).isEmpty());

        try {
            Neighbor primo = nuovoNeighbor(
                    emailPrimo,
                    "SEARCH-" + suffisso,
                    idComunitaPrincipale,
                    StatoNeighbor.VERIFICATO
            );
            primo.setNome(termineUnivoco);
            int idPrimo = neighborDAO.inserisci(primo);
            Neighbor secondo = nuovoNeighbor(
                    emailSecondo,
                    "SEARCH-SECOND-" + suffisso,
                    idComunitaPrincipale,
                    StatoNeighbor.VERIFICATO
            );
            secondo.setNome(termineUnivoco);
            int idSecondo = neighborDAO.inserisci(secondo);

            var risultati = utenteRegistratoDAO.cercaNeighborPerNome(termineUnivoco);

            assertEquals(2, risultati.size());
            assertTrue(risultati.stream().anyMatch(
                    utente -> utente.getIdUtente().equals(idPrimo)
            ));
            assertTrue(risultati.stream().anyMatch(
                    utente -> utente.getIdUtente().equals(idSecondo)
            ));
            assertTrue(risultati.stream().allMatch(
                    utente -> utente.getNome().equals(termineUnivoco)
                            && utente.getCognome().equals("Sintetico")
            ));
            assertTrue(risultati.stream().anyMatch(
                    utente -> utente.getEmail().equals(emailPrimo)
            ));
            assertTrue(risultati.stream().anyMatch(
                    utente -> utente.getEmail().equals(emailSecondo)
            ));
        } finally {
            jdbcTemplate.update(
                    "DELETE FROM utente_registrato WHERE email IN (?, ?)",
                    emailPrimo,
                    emailSecondo
            );
        }
    }

    @Test
    @DisplayName("Password oltre 60 caratteri rifiutata prima dell'hashing")
    void passwordOltreLimiteRifiutataPrimaDiRaggiungereBCrypt() throws Exception {
        String password = "Aa1!".repeat(15) + "x";
        String email = "registration-too-long-password-" + suffisso + "@example.test";
        clearInvocations(passwordEncoderBean);

        HttpResponse<String> response = inviaRegistrazione(
                tokenCsrf(), "password", password, email
        );

        assertTrue(response.statusCode() >= 400 && response.statusCode() < 500);
        assertEquals(0, conteggioUtentiConEmail(email));
        verify(passwordEncoderBean, never()).encode(password);
    }

    @AfterEach
    void rimuoveFixtureSintetiche() {
        SecurityContextHolder.clearContext();
        if (suffisso == null) {
            return;
        }
        jdbcTemplate.update(
                "DELETE FROM richiesta WHERE codice_richiesta = ?",
                "AUTH-REQUEST-" + suffisso
        );
        jdbcTemplate.update("""
                DELETE FROM utente_registrato WHERE email IN (?, ?, ?, ?, ?, ?)
                """,
                emailBeneficiario,
                emailBeneficiarioEstraneo,
                emailNeighbor,
                emailNeighborInAttesa,
                emailCoordinatore,
                emailCoordinatoreEstraneo
        );
        jdbcTemplate.update(
                "DELETE FROM comunita WHERE identificativo IN (?, ?)",
                comunitaPrincipale,
                comunitaSecondaria
        );
    }

    private int conteggioUtentiConEmail(String email) {
        return Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM utente_registrato WHERE lower(email) = lower(?)",
                Integer.class,
                email
        ));
    }

    private int conteggioBeneficiariConEmail(String email) {
        return Objects.requireNonNull(jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM beneficiario b
                JOIN utente_registrato u ON u.id_utente = b.id_utente
                WHERE lower(u.email) = lower(?)
                """,
                Integer.class,
                email
        ));
    }

    private HttpResponse<String> inviaRegistrazione(
            String csrf,
            String campo,
            String valore,
            String email
    ) throws Exception {
        String nome = campo.equals("nome") ? valore : "Èlia Maria";
        String cognome = campo.equals("cognome") ? valore : "Della Válle";
        String indirizzo = campo.equals("indirizzo") ? valore : "Via Roma 12 Salerno";
        String emailRichiesta = campo.equals("email") ? valore : email;
        String password = campo.equals("password") ? valore : "Sicura-2026!";
        String dataNascita = campo.equals("dataNascita")
                ? valore
                : "1990-01-01";
        String body = """
                {
                  "nome": "%s",
                  "cognome": "%s",
                  "dataNascita": "%s",
                  "indirizzo": "%s",
                  "email": "%s",
                  "password": "%s",
                  "idComunita": %d
                }
                """.formatted(
                escapeJson(nome),
                escapeJson(cognome),
                escapeJson(dataNascita),
                escapeJson(indirizzo),
                escapeJson(emailRichiesta),
                escapeJson(password),
                idComunitaPrincipale
        );
        return richiesta("POST", "/api/auth/registrazione", body, null, csrf);
    }

    private String escapeJson(String valore) {
        return valore.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private String bodyRegistrazioneConCampoNullo(
            String campoNullo,
            String email,
            Integer idComunita
    ) {
        String nome = campoNullo != null && campoNullo.equals("nome")
                ? "null"
                : "\"Èlia Maria\"";
        String cognome = campoNullo != null && campoNullo.equals("cognome")
                ? "null"
                : "\"Della Válle\"";
        String dataNascita = campoNullo != null && campoNullo.equals("dataNascita")
                ? "null"
                : "\"1990-01-01\"";
        String indirizzo = campoNullo != null && campoNullo.equals("indirizzo")
                ? "null"
                : "\"Via Roma 12 Salerno\"";
        String emailJson = campoNullo != null && campoNullo.equals("email")
                ? "null"
                : "\"" + escapeJson(email) + "\"";
        String password = campoNullo != null && campoNullo.equals("password")
                ? "null"
                : "\"Sicura-2026!\"";
        String comunitaJson = idComunita == null ? "null" : idComunita.toString();
        return """
                {
                  "nome": %s,
                  "cognome": %s,
                  "dataNascita": %s,
                  "indirizzo": %s,
                  "email": %s,
                  "password": %s,
                  "idComunita": %s
                }
                """.formatted(
                nome,
                cognome,
                dataNascita,
                indirizzo,
                emailJson,
                password,
                comunitaJson
        );
    }

    @Test
    @DisplayName("TC_B_15.1, TC_NB_06.1: identità assente e credenziali errate sono respinte")
    void respingeIdentitaAssenteECredenzialiNonValide() throws Exception {
        HttpResponse<String> me = richiesta("GET", "/api/auth/me", null, null, null);
        assertEquals(401, me.statusCode());

        HttpResponse<String> bachecaSenzaSessione =
                richiesta("GET", "/api/richieste/comunita", null, null, null);
        assertEquals(401, bachecaSenzaSessione.statusCode());

        String csrf = tokenCsrf();
        HttpResponse<String> logoutSenzaCsrf =
                richiesta("POST", "/api/auth/logout", null, null, null);
        assertEquals(401, logoutSenzaCsrf.statusCode());

        HttpResponse<String> emailInesistente =
                login("inesistente-" + suffisso + "@example.test", PASSWORD, csrf);
        HttpResponse<String> passwordErrata =
                login(emailBeneficiario, "password-errata", csrf);
        HttpResponse<String> neighborNonVerificato =
                login(emailNeighborInAttesa, PASSWORD, csrf);

        assertEquals(401, emailInesistente.statusCode());
        assertEquals(401, passwordErrata.statusCode());
        assertEquals(401, neighborNonVerificato.statusCode());
        assertEquals(emailInesistente.body(), passwordErrata.body());
        assertFalse(emailInesistente.body().contains(emailBeneficiario));
    }

    @Test
    @DisplayName("Login dei tre ruoli restituisce identità senza passwordHash")
    void loginValidoPerOgniRuoloNonEsponeHashENecessitaBcrypt() throws Exception {
        String csrf = tokenCsrf();
        assertLoginRuolo(emailBeneficiario, idBeneficiario, "BENEFICIARIO", csrf);
        assertLoginRuolo(emailNeighbor, idNeighbor, "NEIGHBOR", csrf);
        assertLoginRuolo(emailCoordinatore, idCoordinatore, "COORDINATORE", csrf);

        String hash = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT password_hash FROM utente_registrato WHERE email = ?",
                String.class,
                emailBeneficiario
        ));
        assertTrue(hash.startsWith("$2"));
        assertTrue(passwordEncoder.matches(PASSWORD, hash));
        assertNotEquals(PASSWORD, hash);

        jdbcTemplate.update(
                "UPDATE utente_registrato SET password_hash = ? WHERE email = ?",
                PASSWORD,
                emailBeneficiario
        );
        HttpResponse<String> plainPasswordFallback =
                login(emailBeneficiario, PASSWORD, csrf);
        assertEquals(401, plainPasswordFallback.statusCode());
    }

    @Test
    @DisplayName("Il login mantiene compatibilità con password preesistenti oltre 60 caratteri")
    void loginAccettaPasswordPreesistenteOltreIlNuovoLimiteDiRegistrazione() throws Exception {
        String passwordPreesistente = "password-sintetica-preesistente-oltre-sessanta-caratteri-123456";
        assertTrue(passwordPreesistente.length() > 60);
        assertTrue(passwordPreesistente.length() <= 72);
        jdbcTemplate.update(
                "UPDATE utente_registrato SET password_hash = ? WHERE email = ?",
                passwordEncoder.encode(passwordPreesistente),
                emailBeneficiario
        );

        HttpResponse<String> response = login(
                emailBeneficiario, passwordPreesistente, tokenCsrf()
        );

        assertEquals(200, response.statusCode());
    }

    @Test
    @DisplayName("TC_C_09.6/.7: logout richiede CSRF e invalida la sessione")
    void logoutProtettoDaCsrfInvalidaLaSessione() throws Exception {
        String csrf = tokenCsrf();
        HttpResponse<String> login = login(emailBeneficiario, PASSWORD, csrf);
        assertEquals(200, login.statusCode());
        String sessionCookie = sessionCookie(login);

        HttpResponse<String> logoutSenzaToken =
                richiesta("POST", "/api/auth/logout", null, sessionCookie, null);
        assertEquals(403, logoutSenzaToken.statusCode());

        HttpResponse<String> logout =
                richiesta("POST", "/api/auth/logout", null, sessionCookie, csrf);
        assertEquals(204, logout.statusCode());

        HttpResponse<String> meDopoLogout =
                richiesta("GET", "/api/auth/me", null, sessionCookie, null);
        assertEquals(401, meDopoLogout.statusCode());
    }

    @Test
    @DisplayName("TC_NB_06.2, TC_C_02.3: cookie e sessione rispettano il contratto")
    void sessionCookieHaAttributiPrevistiEIdentitaCorrenteRestaStabile() throws Exception {
        HttpResponse<String> csrfBootstrap =
                richiesta("GET", "/api/auth/me", null, null, null);
        assertEquals(401, csrfBootstrap.statusCode());
        String csrfSetCookie = csrfBootstrap.headers().allValues("Set-Cookie").stream()
                .map(Objects::requireNonNull)
                .filter(value -> value.startsWith(CSRF_COOKIE + "="))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Cookie CSRF non emesso"));
        assertFalse(csrfSetCookie.toLowerCase().contains("httponly"));

        String csrf = valoreCookie(csrfSetCookie);
        HttpResponse<String> response = login(emailNeighbor, PASSWORD, csrf);

        assertEquals(200, response.statusCode());
        String setCookie = cookieDiSessione(response);
        assertTrue(setCookie.toLowerCase().contains("httponly"));
        assertTrue(setCookie.toLowerCase().contains("samesite=lax"));
        assertFalse(setCookie.toLowerCase().contains("; secure"));
        assertTrue(response.body().contains("\"ruolo\":\"NEIGHBOR\""));
        assertFalse(response.body().contains("passwordHash"));
        assertFalse(response.body().contains("password_hash"));

        HttpResponse<String> identity =
                richiesta("GET", "/api/auth/me", null, sessionCookie(response), null);
        assertEquals(200, identity.statusCode());
        assertTrue(identity.body().contains("\"idUtente\":" + idNeighbor));
        assertFalse(identity.body().contains("passwordHash"));
    }

    @Test
    @DisplayName("Cookie di sessione e CSRF sono Secure quando la richiesta è HTTPS")
    void cookieSonoSecureQuandoRichiestaArrivaSuHttps() throws Exception {
        HttpResponse<String> csrfBootstrap = richiesta(
                "GET",
                "/api/auth/me",
                null,
                null,
                null,
                true
        );
        assertEquals(401, csrfBootstrap.statusCode());
        String csrfSetCookie = csrfBootstrap.headers().allValues("Set-Cookie").stream()
                .map(Objects::requireNonNull)
                .filter(value -> value.startsWith(CSRF_COOKIE + "="))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Cookie CSRF non emesso"));
        assertTrue(csrfSetCookie.toLowerCase().contains("; secure"));

        HttpResponse<String> response = login(
                emailNeighbor, PASSWORD, valoreCookie(csrfSetCookie), true
        );

        assertEquals(200, response.statusCode());
        assertTrue(cookieDiSessione(response).toLowerCase().contains("; secure"));
    }

    @Test
    @DisplayName("TC_B_15.2, TC_NB_06.2, TC_C_02.1-.3, TC_C_09.6/.7: policy server-side")
    void applicaRuoloComunitaPartecipazioneEStatoNeighborCorrente() {
        var beneficiario = autenticazione(idBeneficiario, RuoloUtente.BENEFICIARIO, idComunitaPrincipale);
        var beneficiarioEstraneo = autenticazione(
                idBeneficiarioEstraneo, RuoloUtente.BENEFICIARIO, idComunitaSecondaria
        );
        var neighbor = autenticazione(idNeighbor, RuoloUtente.NEIGHBOR, idComunitaPrincipale);
        var neighborInAttesa = autenticazione(
                idNeighborInAttesa, RuoloUtente.NEIGHBOR, idComunitaPrincipale
        );
        var coordinatore = autenticazione(
                idCoordinatore, RuoloUtente.COORDINATORE, idComunitaPrincipale
        );
        var coordinatoreEstraneo = autenticazione(
                idCoordinatoreEstraneo, RuoloUtente.COORDINATORE, idComunitaSecondaria
        );

        assertFalse(autorizzazioneService.beneficiarioTitolareRichiesta(idRichiesta, null));
        assertFalse(autorizzazioneService.partecipanteRichiesta(idRichiesta, null));
        assertFalse(autorizzazioneService.neighborDellaComunita(idComunitaPrincipale, null));
        assertFalse(autorizzazioneService.coordinatoreDellaComunita(idComunitaPrincipale, null));

        assertTrue(autorizzazioneService.beneficiarioTitolareRichiesta(idRichiesta, beneficiario));
        assertFalse(autorizzazioneService.beneficiarioTitolareRichiesta(idRichiesta, beneficiarioEstraneo));
        assertFalse(autorizzazioneService.beneficiarioTitolareRichiesta(idRichiesta, neighbor));

        assertTrue(autorizzazioneService.partecipanteRichiesta(idRichiesta, beneficiario));
        assertTrue(autorizzazioneService.partecipanteRichiesta(idRichiesta, neighbor));
        assertFalse(autorizzazioneService.partecipanteRichiesta(idRichiesta, beneficiarioEstraneo));
        assertFalse(autorizzazioneService.partecipanteRichiesta(idRichiesta, coordinatore));

        assertTrue(autorizzazioneService.neighborDellaComunita(idComunitaPrincipale, neighbor));
        assertFalse(autorizzazioneService.neighborDellaComunita(idComunitaSecondaria, neighbor));
        assertFalse(autorizzazioneService.neighborDellaComunita(idComunitaPrincipale, neighborInAttesa));
        assertTrue(autorizzazioneService.coordinatoreDellaComunita(
                idComunitaPrincipale, coordinatore
        ));
        assertFalse(autorizzazioneService.coordinatoreDellaComunita(
                idComunitaPrincipale, coordinatoreEstraneo
        ));
        assertFalse(autorizzazioneService.coordinatoreDellaComunita(
                idComunitaPrincipale, beneficiario
        ));

        assertTrue(neighborDAO.disattiva(codiceNeighbor, "Disattivazione sintetica"));
        SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
        securityContext.setAuthentication(neighbor);
        SecurityContextHolder.setContext(securityContext);
        try {
            assertFalse(autorizzazioneService.neighborDellaComunita(
                    idComunitaPrincipale,
                    neighbor
            ));
            assertFalse(autorizzazioneService.partecipanteRichiesta(idRichiesta, neighbor));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    @DisplayName("TC_C_09.6/.7: disattivazione revoca la sessione HTTP Neighbor")
    void neighborDisattivatoVieneRevocatoSullaSessioneAttiva() throws Exception {
        String csrf = tokenCsrf();
        HttpResponse<String> login = login(emailNeighbor, PASSWORD, csrf);
        assertEquals(200, login.statusCode());
        String sessionCookie = sessionCookie(login);

        HttpResponse<String> identityPrimaDellaDisattivazione =
                richiesta("GET", "/api/auth/me", null, sessionCookie, null);
        assertEquals(200, identityPrimaDellaDisattivazione.statusCode());

        assertTrue(neighborDAO.disattiva(codiceNeighbor, "Disattivazione sintetica"));

        HttpResponse<String> identityDopoDisattivazione =
                richiesta("GET", "/api/auth/me", null, sessionCookie, null);
        assertEquals(401, identityDopoDisattivazione.statusCode());
    }

    private void assertLoginRuolo(
            String email,
            int idUtente,
            String ruolo,
            String csrf
    ) throws Exception {
        HttpResponse<String> response = login(email, PASSWORD, csrf);
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"idUtente\":" + idUtente));
        assertTrue(response.body().contains("\"ruolo\":\"" + ruolo + "\""));
        assertFalse(response.body().contains("passwordHash"));
        assertFalse(response.body().contains("password_hash"));
        String hash = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT password_hash FROM utente_registrato WHERE email = ?",
                String.class,
                email
        ));
        assertTrue(hash.startsWith("$2"));
        assertTrue(passwordEncoder.matches(PASSWORD, hash));
        assertFalse(response.body().contains(hash));
        assertNotNull(sessionCookie(response));
    }

    private String tokenCsrf() throws Exception {
        HttpResponse<String> response = richiesta(
                "GET",
                "/api/auth/me",
                null,
                null,
                null
        );
        assertEquals(401, response.statusCode());
        String setCookie = response.headers().allValues("Set-Cookie").stream()
                .map(Objects::requireNonNull)
                .filter(value -> value.startsWith(CSRF_COOKIE + "="))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Cookie CSRF non emesso"));
        return valoreCookie(setCookie);
    }

    private HttpResponse<String> login(
            String email,
            String password,
            String csrf
    ) throws Exception {
        return login(email, password, csrf, false);
    }

    private HttpResponse<String> login(
            String email,
            String password,
            String csrf,
            boolean richiestaHttps
    ) throws Exception {
        String body = """
                {"email":"%s","password":"%s"}
                """.formatted(email, password);
        return richiesta("POST", "/api/auth/login", body, null, csrf, richiestaHttps);
    }

    private HttpResponse<String> richiesta(
            String metodo,
            String percorso,
            String body,
            String sessionCookie,
            String csrf
    ) throws Exception {
        return richiesta(metodo, percorso, body, sessionCookie, csrf, false);
    }

    private HttpResponse<String> richiesta(
            String metodo,
            String percorso,
            String body,
            String sessionCookie,
            String csrf,
            boolean richiestaHttps
    ) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + percorso))
                .header("Accept", "application/json");
        if (richiestaHttps) {
            request.header("X-Forwarded-Proto", "https");
        }
        String cookieHeader = sessionCookie;
        if (csrf != null) {
            cookieHeader = aggiungiCookie(sessionCookie, CSRF_COOKIE + "=" + csrf);
            request.header(CSRF_HEADER, csrf);
        }
        if (cookieHeader != null) {
            request.header("Cookie", cookieHeader);
        }
        if (body != null) {
            request.header("Content-Type", "application/json")
                    .method(metodo, HttpRequest.BodyPublishers.ofString(body));
        } else {
            request.method(metodo, HttpRequest.BodyPublishers.noBody());
        }
        return httpClient.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private String aggiungiCookie(String cookieEsistente, String cookieNuovo) {
        return cookieEsistente == null ? cookieNuovo : cookieEsistente + "; " + cookieNuovo;
    }

    private String sessionCookie(HttpResponse<String> response) {
        String setCookie = cookieDiSessione(response);
        return "JSESSIONID=" + valoreCookie(setCookie);
    }

    private String cookieDiSessione(HttpResponse<String> response) {
        return response.headers().allValues("Set-Cookie").stream()
                .map(Objects::requireNonNull)
                .filter(value -> value.startsWith("JSESSIONID="))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Cookie di sessione non emesso"));
    }

    private String valoreCookie(String setCookie) {
        return setCookie.substring(setCookie.indexOf('=') + 1, setCookie.indexOf(';'));
    }

    private UsernamePasswordAuthenticationToken autenticazione(
            int idUtente,
            String ruolo,
            int idComunita
    ) {
        UtenteAutenticato principal = new UtenteAutenticato(
                idUtente,
                "Utente",
                "Sintetico",
                "principal-" + idUtente + "@example.test",
                passwordEncoder.encode(PASSWORD),
                ruolo,
                idComunita,
                true
        );
        return UsernamePasswordAuthenticationToken.authenticated(
                principal,
                null,
                principal.getAuthorities()
        );
    }

    private Comunita nuovaComunita(String identificativo) {
        Comunita comunita = new Comunita();
        comunita.setIdentificativo(identificativo);
        comunita.setNome("Comunita sintetica");
        return comunita;
    }

    private Beneficiario nuovoBeneficiario(String email, int idComunita) {
        Beneficiario beneficiario = new Beneficiario();
        beneficiario.setNome("Beneficiario");
        beneficiario.setCognome("Sintetico");
        beneficiario.setEmail(email);
        beneficiario.setPasswordHash(passwordEncoder.encode(PASSWORD));
        beneficiario.setCodiceBeneficiario("BENEFICIARY-" + suffisso + "-" + email.hashCode());
        beneficiario.setIdComunita(idComunita);
        return beneficiario;
    }

    private Neighbor nuovoNeighbor(
            String email,
            String codice,
            int idComunita,
            StatoNeighbor stato
    ) {
        Neighbor neighbor = new Neighbor();
        neighbor.setNome("Neighbor");
        neighbor.setCognome("Sintetico");
        neighbor.setEmail(email);
        neighbor.setPasswordHash(passwordEncoder.encode(PASSWORD));
        neighbor.setCodiceNeighbor(codice);
        neighbor.setStatoNeighbor(stato);
        neighbor.setTipoDocumento("Documento sintetico");
        neighbor.setCodiceDocumento("DOC-" + suffisso + "-" + email.hashCode());
        neighbor.setIdComunita(idComunita);
        return neighbor;
    }

    private Coordinatore nuovoCoordinatore(String email, int idComunita) {
        Coordinatore coordinatore = new Coordinatore();
        coordinatore.setNome("Coordinatore");
        coordinatore.setCognome("Sintetico");
        coordinatore.setEmail(email);
        coordinatore.setPasswordHash(passwordEncoder.encode(PASSWORD));
        coordinatore.setCodiceCoordinatore(
                (int) Math.floorMod(System.nanoTime(), 1_000_000_000L)
        );
        coordinatore.setIdComunita(idComunita);
        return coordinatore;
    }
}
