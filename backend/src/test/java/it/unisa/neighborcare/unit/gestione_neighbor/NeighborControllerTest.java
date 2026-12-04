package it.unisa.neighborcare.unit.gestione_neighbor;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.neighborcare.model.entity.Neighbor;
import it.unisa.neighborcare.model.entity.StatoNeighbor;
import it.unisa.neighborcare.sottosistemi.gestione_neighbor.controller.DisattivazioneNeighborRequestDTO;
import it.unisa.neighborcare.sottosistemi.gestione_neighbor.controller.NeighborController;
import it.unisa.neighborcare.sottosistemi.gestione_neighbor.controller.NeighborInAttesaDTO;
import it.unisa.neighborcare.sottosistemi.gestione_neighbor.controller.NeighborVerificatoDTO;
import it.unisa.neighborcare.sottosistemi.gestione_neighbor.controller.ProfiloNeighborDTO;
import it.unisa.neighborcare.sottosistemi.gestione_neighbor.controller.ProfiloNeighborVerificatoDTO;
import it.unisa.neighborcare.sottosistemi.gestione_neighbor.service.MotivoDisattivazione;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.ApplicationFacade;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.UtenteAutenticato;

@ExtendWith(MockitoExtension.class)
class NeighborControllerTest {
    private static final String CODICE_NEIGHBOR = "NB0012";
    private static final Integer ID_COMUNITA = 3;

    @Mock
    private ApplicationFacade applicationFacade;

    @InjectMocks
    private NeighborController neighborController;

    @Test
    void ottieneSoloIProfiliInAttesaDellaComunitaAutenticata() {
        when(applicationFacade.ottieniNeighborsInAttesa(ID_COMUNITA))
            .thenReturn(List.of(neighbor()));

        List<NeighborInAttesaDTO> result =
            neighborController.ottieniNeighborsInAttesa(coordinatoreAutenticato());

        assertEquals(
            List.of(new NeighborInAttesaDTO(CODICE_NEIGHBOR, "Ada", "Rossi")),
            result
        );
        verify(applicationFacade).ottieniNeighborsInAttesa(ID_COMUNITA);
    }

    @Test
    void ottieneNeighborVerificatiComeDtoMinimaliDellaComunitaAutenticata() {
        when(applicationFacade.ottieniNeighborsVerificati(ID_COMUNITA))
            .thenReturn(List.of(neighbor()));

        List<NeighborVerificatoDTO> result =
            neighborController.ottieniNeighborsVerificati(coordinatoreAutenticato());

        assertEquals(
            List.of(new NeighborVerificatoDTO(CODICE_NEIGHBOR, "Ada", "Rossi")),
            result
        );
        verify(applicationFacade).ottieniNeighborsVerificati(ID_COMUNITA);
    }

    @Test
    void ottieneProfiloVerificatoComeDtoEssenziale() {
        when(applicationFacade.ottieniProfiloNeighborVerificato(CODICE_NEIGHBOR, ID_COMUNITA))
            .thenReturn(neighbor());

        ProfiloNeighborVerificatoDTO result =
            neighborController.ottieniProfiloVerificato(
                CODICE_NEIGHBOR,
                coordinatoreAutenticato()
            );

        assertEquals(
            new ProfiloNeighborVerificatoDTO(CODICE_NEIGHBOR, "Ada", "Rossi"),
            result
        );
        verify(applicationFacade).ottieniProfiloNeighborVerificato(CODICE_NEIGHBOR, ID_COMUNITA);
    }

    @Test
    void ottieneIlProfiloRichiestoLimitatoAllaComunitaAutenticata() {
        Neighbor neighbor = neighbor();
        neighbor.setDataNascita(LocalDate.of(1980, 4, 12));
        neighbor.setIndirizzo("Via di prova 1");
        neighbor.setEmail("ada@example.test");
        neighbor.setTipoDocumento("Carta di identita");
        neighbor.setCodiceDocumento("DOC-SINTETICO");
        neighbor.setImmagineDocumento(new byte[] {1, 2});
        neighbor.setPasswordHash("hash-sintetico");
        when(applicationFacade.ottieniProfiloNeighborInAttesa(CODICE_NEIGHBOR, ID_COMUNITA))
            .thenReturn(neighbor);

        ProfiloNeighborDTO result =
            neighborController.ottieniProfilo(CODICE_NEIGHBOR, coordinatoreAutenticato());

        assertEquals(CODICE_NEIGHBOR, result.codiceNeighbor());
        assertEquals("Ada", result.nome());
        assertEquals("Rossi", result.cognome());
        assertEquals(LocalDate.of(1980, 4, 12), result.dataNascita());
        assertEquals("Via di prova 1", result.indirizzo());
        assertEquals("ada@example.test", result.email());
        assertEquals("Carta di identita", result.tipoDocumento());
        assertEquals("DOC-SINTETICO", result.codiceDocumento());
        assertArrayEquals(new byte[] {1, 2}, result.immagineDocumento());
        verify(applicationFacade).ottieniProfiloNeighborInAttesa(CODICE_NEIGHBOR, ID_COMUNITA);
    }

    @Test
    void confermaVerificaPerLaComunitaAutenticata() {
        var response = neighborController.attivaNeighbor(CODICE_NEIGHBOR, coordinatoreAutenticato());

        assertNotNull(response);
        verify(applicationFacade).attivaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA);
    }

    @Test
    void rifiutaNeighborPerLaComunitaAutenticata() {
        var response = neighborController.rifiutaNeighbor(CODICE_NEIGHBOR, coordinatoreAutenticato());

        assertNotNull(response);
        verify(applicationFacade).rifiutaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA);
    }

    @Test
    void tcC09DisattivaNeighborPerLaComunitaAutenticata() {
        DisattivazioneNeighborRequestDTO richiesta = new DisattivazioneNeighborRequestDTO(
            MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
            "Note sintetiche"
        );

        var response = neighborController.disattivaNeighbor(
            CODICE_NEIGHBOR,
            richiesta,
            coordinatoreAutenticato()
        );

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        verify(applicationFacade).disattivaNeighbor(
            CODICE_NEIGHBOR,
            ID_COMUNITA,
            MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
            "Note sintetiche"
        );
    }

    @Test
    void inoltraUnaRichiestaNullComeMotivoEAnnotazioniAssenti() {
        neighborController.disattivaNeighbor(
            CODICE_NEIGHBOR,
            null,
            coordinatoreAutenticato()
        );

        verify(applicationFacade).disattivaNeighbor(
            CODICE_NEIGHBOR,
            ID_COMUNITA,
            null,
            null
        );
    }

    @Test
    void conservaGliErroriHttpDelServizioDiDisattivazione() {
        for (HttpStatus status : List.of(
            HttpStatus.BAD_REQUEST,
            HttpStatus.NOT_FOUND,
            HttpStatus.CONFLICT
        )) {
            org.mockito.Mockito.doThrow(new ResponseStatusException(status))
                .when(applicationFacade)
                .disattivaNeighbor(
                    CODICE_NEIGHBOR,
                    ID_COMUNITA,
                    MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
                    null
                );

            ResponseStatusException errore = assertThrows(
                ResponseStatusException.class,
                () -> neighborController.disattivaNeighbor(
                    CODICE_NEIGHBOR,
                    new DisattivazioneNeighborRequestDTO(
                        MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
                        null
                    ),
                    coordinatoreAutenticato()
                )
            );

            assertEquals(status, errore.getStatusCode());
            org.mockito.Mockito.reset(applicationFacade);
        }
    }

    @Test
    void endpointDiElencoProfiloEDisattivazioneEspongonoGliStatusHttpAttesi() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(neighborController).build();
        Authentication coordinatore = coordinatoreAutenticato();
        when(applicationFacade.ottieniNeighborsVerificati(ID_COMUNITA))
            .thenReturn(List.of(neighbor()));
        when(applicationFacade.ottieniProfiloNeighborVerificato(CODICE_NEIGHBOR, ID_COMUNITA))
            .thenReturn(neighbor());

        mockMvc.perform(get("/api/coordinatore/neighbors/verificati").principal(coordinatore))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].codiceNeighbor").value(CODICE_NEIGHBOR));
        mockMvc.perform(
            get("/api/coordinatore/neighbors/verificati/{codiceNeighbor}", CODICE_NEIGHBOR)
                .principal(coordinatore)
        )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nome").value("Ada"));
        mockMvc.perform(
            post("/api/coordinatore/neighbors/{codiceNeighbor}/disattivazione", CODICE_NEIGHBOR)
                .principal(coordinatore)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"motivoDisattivazione":"DIMISSIONI_VOLONTARIE","note":null}
                    """)
        ).andExpect(status().isNoContent());
    }

    @Test
    void endpointRifiutaRichiesteSenzaAutenticazioneEOltreIlRuolo() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(neighborController).build();

        mockMvc.perform(get("/api/coordinatore/neighbors/verificati"))
            .andExpect(status().isUnauthorized());
        mockMvc.perform(
            get("/api/coordinatore/neighbors/verificati")
                .principal(autenticazione(
                    new UtenteAutenticato(
                        12, "Ada", "Rossi", "ada@example.test", "hash-sintetico",
                        "BENEFICIARIO", ID_COMUNITA, true
                    ),
                    "ROLE_COORDINATORE"
                ))
        ).andExpect(status().isForbidden());
    }

    @Test
    void endpointRifiutaUnaCausaleNonPrevistaDallEnum() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(neighborController).build();

        mockMvc.perform(
            post("/api/coordinatore/neighbors/{codiceNeighbor}/disattivazione", CODICE_NEIGHBOR)
                .principal(coordinatoreAutenticato())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"motivoDisattivazione":"CAUSALE_NON_PREVISTA","note":null}
                    """)
        ).andExpect(status().isBadRequest());

        verify(applicationFacade, never()).disattivaNeighbor(
            CODICE_NEIGHBOR,
            ID_COMUNITA,
            MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
            null
        );
    }

    @Test
    void endpointPropagaLeRisposteHttpDiValidazioneEConflitto() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(neighborController).build();
        Authentication coordinatore = coordinatoreAutenticato();

        for (HttpStatus risposta : List.of(
            HttpStatus.BAD_REQUEST,
            HttpStatus.NOT_FOUND,
            HttpStatus.CONFLICT
        )) {
            org.mockito.Mockito.doThrow(new ResponseStatusException(risposta))
                .when(applicationFacade)
                .disattivaNeighbor(
                    CODICE_NEIGHBOR,
                    ID_COMUNITA,
                    MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
                    null
                );

            mockMvc.perform(
                post("/api/coordinatore/neighbors/{codiceNeighbor}/disattivazione", CODICE_NEIGHBOR)
                    .principal(coordinatore)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                        {"motivoDisattivazione":"DIMISSIONI_VOLONTARIE","note":null}
                        """)
            ).andExpect(status().is(risposta.value()));

            org.mockito.Mockito.reset(applicationFacade);
        }
    }

    @Test
    void nonAccettaUnCoordinatoreNonAutenticatoOPrivoDiComunita() {
        ResponseStatusException erroreNonAutenticato = assertThrows(
            ResponseStatusException.class,
            () -> neighborController.ottieniNeighborsVerificati(null)
        );
        assertEquals(HttpStatus.UNAUTHORIZED, erroreNonAutenticato.getStatusCode());
        Authentication nonAutenticato = UsernamePasswordAuthenticationToken.unauthenticated(
            coordinatore(ID_COMUNITA),
            null
        );
        assertThrows(
            ResponseStatusException.class,
            () -> neighborController.ottieniNeighborsInAttesa(nonAutenticato)
        );
        ResponseStatusException nonCoordinatore = assertThrows(
            ResponseStatusException.class,
            () -> neighborController.ottieniNeighborsInAttesa(
                autenticazione(new UtenteAutenticato(
                    12, "Ada", "Rossi", "ada@example.test", "hash-sintetico",
                    "BENEFICIARIO", ID_COMUNITA, true
                ), "ROLE_COORDINATORE")
            )
        );
        assertEquals(HttpStatus.FORBIDDEN, nonCoordinatore.getStatusCode());
        assertThrows(
            ResponseStatusException.class,
            () -> neighborController.ottieniNeighborsInAttesa(
                autenticazione(coordinatore(null), "ROLE_COORDINATORE")
            )
        );
        verify(applicationFacade, never()).ottieniNeighborsInAttesa(ID_COMUNITA);
    }

    @Test
    void nonAccettaPrincipalNonRiconosciutiComeCoordinatore() {
        Authentication authentication = autenticazione("principal-non-valido", "ROLE_COORDINATORE");

        assertThrows(
            ResponseStatusException.class,
            () -> neighborController.attivaNeighbor(CODICE_NEIGHBOR, authentication)
        );

        verify(applicationFacade, never()).attivaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA);
    }

    @Test
    void nonAccettaUnUtenteAutenticatoConRuoloDiversoSuNessunEndpoint() {
        Authentication authentication = autenticazione(
            coordinatore(ID_COMUNITA),
            "ROLE_BENEFICIARIO"
        );

        assertThrows(
            ResponseStatusException.class,
            () -> neighborController.ottieniNeighborsInAttesa(authentication)
        );
        assertThrows(
            ResponseStatusException.class,
            () -> neighborController.ottieniProfilo(CODICE_NEIGHBOR, authentication)
        );
        assertThrows(
            ResponseStatusException.class,
            () -> neighborController.attivaNeighbor(CODICE_NEIGHBOR, authentication)
        );
        assertThrows(
            ResponseStatusException.class,
            () -> neighborController.rifiutaNeighbor(CODICE_NEIGHBOR, authentication)
        );
        assertThrows(
            ResponseStatusException.class,
            () -> neighborController.disattivaNeighbor(
                CODICE_NEIGHBOR,
                new DisattivazioneNeighborRequestDTO(
                    MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
                    null
                ),
                authentication
            )
        );

        verify(applicationFacade, never()).ottieniNeighborsInAttesa(ID_COMUNITA);
        verify(applicationFacade, never()).ottieniProfiloNeighborInAttesa(
            CODICE_NEIGHBOR,
            ID_COMUNITA
        );
        verify(applicationFacade, never()).attivaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA);
        verify(applicationFacade, never()).rifiutaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA);
        verify(applicationFacade, never()).disattivaNeighbor(
            CODICE_NEIGHBOR,
            ID_COMUNITA,
            MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
            null
        );
    }

    @Test
    void nonAccettaCoordinatoreSenzaComunitaSuNessunEndpoint() {
        Authentication authentication = autenticazione(coordinatore(null), "ROLE_COORDINATORE");

        assertThrows(
            ResponseStatusException.class,
            () -> neighborController.ottieniNeighborsInAttesa(authentication)
        );
        assertThrows(
            ResponseStatusException.class,
            () -> neighborController.ottieniProfilo(CODICE_NEIGHBOR, authentication)
        );
        assertThrows(
            ResponseStatusException.class,
            () -> neighborController.attivaNeighbor(CODICE_NEIGHBOR, authentication)
        );
        assertThrows(
            ResponseStatusException.class,
            () -> neighborController.rifiutaNeighbor(CODICE_NEIGHBOR, authentication)
        );
        assertThrows(
            ResponseStatusException.class,
            () -> neighborController.disattivaNeighbor(
                CODICE_NEIGHBOR,
                new DisattivazioneNeighborRequestDTO(
                    MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
                    null
                ),
                authentication
            )
        );

        verify(applicationFacade, never()).ottieniNeighborsInAttesa(ID_COMUNITA);
        verify(applicationFacade, never()).ottieniProfiloNeighborInAttesa(
            CODICE_NEIGHBOR,
            ID_COMUNITA
        );
        verify(applicationFacade, never()).attivaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA);
        verify(applicationFacade, never()).rifiutaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA);
        verify(applicationFacade, never()).disattivaNeighbor(
            CODICE_NEIGHBOR,
            ID_COMUNITA,
            MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
            null
        );
    }

    private static Neighbor neighbor() {
        Neighbor neighbor = new Neighbor();
        neighbor.setCodiceNeighbor(CODICE_NEIGHBOR);
        neighbor.setNome("Ada");
        neighbor.setCognome("Rossi");
        neighbor.setStatoNeighbor(StatoNeighbor.IN_ATTESA_DI_VERIFICA);
        return neighbor;
    }

    private static Authentication coordinatoreAutenticato() {
        return autenticazione(coordinatore(ID_COMUNITA), "ROLE_COORDINATORE");
    }

    private static UtenteAutenticato coordinatore(Integer idComunita) {
        return new UtenteAutenticato(
            12, "Coordinatore", "Sintetico", "coordinatore@example.test", "hash-sintetico",
            "COORDINATORE", idComunita, true
        );
    }

    private static Authentication autenticazione(Object principal, String authority) {
        return UsernamePasswordAuthenticationToken.authenticated(
            principal,
            null,
            List.of(new SimpleGrantedAuthority(authority))
        );
    }
}
