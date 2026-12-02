package it.unisa.neighborcare.unit.gestione_comunita;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import it.unisa.neighborcare.model.dao.NeighborDAO;
import it.unisa.neighborcare.model.entity.Neighbor;
import it.unisa.neighborcare.sottosistemi.gestione_comunita.service.ComunitaService;

@ExtendWith(MockitoExtension.class)
class ComunitaServiceTest {
    private static final Integer ID_COMUNITA = 3;

    @Mock
    private NeighborDAO neighborDAO;

    @InjectMocks
    private ComunitaService comunitaService;

    @Test
    void ottieneNeighborInAttesaDallaComunitaIndicata() {
        List<Neighbor> neighbors = List.of(new Neighbor());
        when(neighborDAO.trovaInAttesaPerComunita(ID_COMUNITA)).thenReturn(neighbors);

        assertSame(neighbors, comunitaService.ottieniNeighborsInAttesa(ID_COMUNITA));

        verify(neighborDAO).trovaInAttesaPerComunita(ID_COMUNITA);
    }

    @Test
    void propagaGliErroriDiCaricamentoDellElenco() {
        when(neighborDAO.trovaInAttesaPerComunita(ID_COMUNITA))
            .thenThrow(new IllegalStateException("errore sintetico di caricamento"));

        assertThrows(
            IllegalStateException.class,
            () -> comunitaService.ottieniNeighborsInAttesa(ID_COMUNITA)
        );
    }
}
