package it.unisa.neighborcare.integration;

import it.unisa.neighborcare.model.dao.BeneficiarioDAO;
import it.unisa.neighborcare.model.dao.ComunitaDAO;
import it.unisa.neighborcare.model.dao.CoordinatoreDAO;
import it.unisa.neighborcare.model.dao.NeighborDAO;
import it.unisa.neighborcare.model.dao.RichiestaDAO;
import it.unisa.neighborcare.model.entity.Beneficiario;
import it.unisa.neighborcare.model.entity.Comunita;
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
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
    private BeneficiarioDAO beneficiarioDAO;

    @Autowired
    private CoordinatoreDAO coordinatoreDAO;

    @Autowired
    private RichiestaDAO richiestaDAO;

    @Autowired
    private AutorizzazioneService autorizzazioneService;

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

        HttpResponse<String> emailInesistente = login(
                "inesistente-" + suffisso + "@example.test", PASSWORD, csrf, null
        );
        HttpResponse<String> passwordErrata =
                login(emailBeneficiario, "password-errata", csrf, null);
        HttpResponse<String> neighborNonVerificato =
                login(emailNeighborInAttesa, PASSWORD, csrf, null);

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

        String hash = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM utente_registrato WHERE email = ?",
                String.class,
                emailBeneficiario
        );
        assertNotNull(hash);
        assertTrue(hash.startsWith("$2"));
        assertTrue(passwordEncoder.matches(PASSWORD, hash));
        assertFalse(hash.equals(PASSWORD));

        jdbcTemplate.update(
                "UPDATE utente_registrato SET password_hash = ? WHERE email = ?",
                PASSWORD,
                emailBeneficiario
        );
        HttpResponse<String> plainPasswordFallback =
                login(emailBeneficiario, PASSWORD, csrf, null);
        assertEquals(401, plainPasswordFallback.statusCode());
    }

    @Test
    @DisplayName("TC_C_09.6/.7: logout richiede CSRF e invalida la sessione")
    void logoutProtettoDaCsrfInvalidaLaSessione() throws Exception {
        String csrf = tokenCsrf();
        HttpResponse<String> login = login(emailBeneficiario, PASSWORD, csrf, null);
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
                .filter(value -> value.startsWith(CSRF_COOKIE + "="))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Cookie CSRF non emesso"));
        assertFalse(csrfSetCookie.toLowerCase().contains("httponly"));

        String csrf = valoreCookie(csrfSetCookie);
        HttpResponse<String> response = login(emailNeighbor, PASSWORD, csrf, null);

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
                .filter(value -> value.startsWith(CSRF_COOKIE + "="))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Cookie CSRF non emesso"));
        assertTrue(csrfSetCookie.toLowerCase().contains("; secure"));

        HttpResponse<String> response = login(
                emailNeighbor, PASSWORD, valoreCookie(csrfSetCookie), null, true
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
        HttpResponse<String> login = login(emailNeighbor, PASSWORD, csrf, null);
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
        HttpResponse<String> response = login(email, PASSWORD, csrf, null);
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"idUtente\":" + idUtente));
        assertTrue(response.body().contains("\"ruolo\":\"" + ruolo + "\""));
        assertFalse(response.body().contains("passwordHash"));
        assertFalse(response.body().contains("password_hash"));
        String hash = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM utente_registrato WHERE email = ?",
                String.class,
                email
        );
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
                .filter(value -> value.startsWith(CSRF_COOKIE + "="))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Cookie CSRF non emesso"));
        return valoreCookie(setCookie);
    }

    private HttpResponse<String> login(
            String email,
            String password,
            String csrf,
            String sessionCookie
    ) throws Exception {
        return login(email, password, csrf, sessionCookie, false);
    }

    private HttpResponse<String> login(
            String email,
            String password,
            String csrf,
            String sessionCookie,
            boolean richiestaHttps
    ) throws Exception {
        String body = """
                {"email":"%s","password":"%s"}
                """.formatted(email, password);
        return richiesta("POST", "/api/auth/login", body, sessionCookie, csrf, richiestaHttps);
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
