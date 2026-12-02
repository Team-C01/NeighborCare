package it.unisa.neighborcare.unit.gestione_neighbor;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.neighborcare.model.entity.Neighbor;
import it.unisa.neighborcare.model.entity.StatoNeighbor;
import it.unisa.neighborcare.sottosistemi.gestione_neighbor.controller.NeighborController;
import it.unisa.neighborcare.sottosistemi.gestione_neighbor.controller.NeighborInAttesaDTO;
import it.unisa.neighborcare.sottosistemi.gestione_neighbor.controller.ProfiloNeighborDTO;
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
    void nonAccettaUnCoordinatoreNonAutenticatoOPrivoDiComunita() {
        assertThrows(
            ResponseStatusException.class,
            () -> neighborController.ottieniNeighborsInAttesa(null)
        );
        Authentication nonAutenticato = UsernamePasswordAuthenticationToken.unauthenticated(
            coordinatore(ID_COMUNITA),
            null
        );
        assertThrows(
            ResponseStatusException.class,
            () -> neighborController.ottieniNeighborsInAttesa(nonAutenticato)
        );
        assertThrows(
            ResponseStatusException.class,
            () -> neighborController.ottieniNeighborsInAttesa(
                autenticazione(new UtenteAutenticato(
                    12, "Ada", "Rossi", "ada@example.test", "hash-sintetico",
                    "BENEFICIARIO", ID_COMUNITA, true
                ), "ROLE_COORDINATORE")
            )
        );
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

        verify(applicationFacade, never()).ottieniNeighborsInAttesa(ID_COMUNITA);
        verify(applicationFacade, never()).ottieniProfiloNeighborInAttesa(
            CODICE_NEIGHBOR,
            ID_COMUNITA
        );
        verify(applicationFacade, never()).attivaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA);
        verify(applicationFacade, never()).rifiutaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA);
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

        verify(applicationFacade, never()).ottieniNeighborsInAttesa(ID_COMUNITA);
        verify(applicationFacade, never()).ottieniProfiloNeighborInAttesa(
            CODICE_NEIGHBOR,
            ID_COMUNITA
        );
        verify(applicationFacade, never()).attivaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA);
        verify(applicationFacade, never()).rifiutaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA);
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
