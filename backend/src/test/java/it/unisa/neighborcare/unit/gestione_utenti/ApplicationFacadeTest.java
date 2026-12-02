package it.unisa.neighborcare.unit.gestione_utenti;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import it.unisa.neighborcare.model.entity.Neighbor;
import it.unisa.neighborcare.sottosistemi.gestione_comunita.service.ComunitaService;
import it.unisa.neighborcare.sottosistemi.gestione_neighbor.service.NeighborService;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.ApplicationFacade;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.LoginService;

@ExtendWith(MockitoExtension.class)
class ApplicationFacadeTest {
    private static final String CODICE_NEIGHBOR = "NB0012";
    private static final Integer ID_COMUNITA = 3;

    @Mock
    private LoginService loginService;

    @Mock
    private NeighborService neighborService;

    @Mock
    private ComunitaService comunitaService;

    private ApplicationFacade applicationFacade;

    @BeforeEach
    void setUp() {
        applicationFacade = new ApplicationFacade(loginService, neighborService, comunitaService);
    }

    @Test
    void inoltraElencoEProfiloAlServizioCorretto() {
        List<Neighbor> neighbors = List.of(new Neighbor());
        Neighbor profilo = new Neighbor();
        when(comunitaService.ottieniNeighborsInAttesa(ID_COMUNITA)).thenReturn(neighbors);
        when(neighborService.ottieniProfiloInAttesa(CODICE_NEIGHBOR, ID_COMUNITA))
            .thenReturn(profilo);

        assertSame(neighbors, applicationFacade.ottieniNeighborsInAttesa(ID_COMUNITA));
        assertSame(
            profilo,
            applicationFacade.ottieniProfiloNeighborInAttesa(CODICE_NEIGHBOR, ID_COMUNITA)
        );

        verify(comunitaService).ottieniNeighborsInAttesa(ID_COMUNITA);
        verify(neighborService).ottieniProfiloInAttesa(CODICE_NEIGHBOR, ID_COMUNITA);
    }

    @Test
    void inoltraVerificaERifiutoAlServizioNeighbor() {
        applicationFacade.attivaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA);
        applicationFacade.rifiutaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA);

        verify(neighborService).attivaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA);
        verify(neighborService).rifiutaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA);
    }
}
