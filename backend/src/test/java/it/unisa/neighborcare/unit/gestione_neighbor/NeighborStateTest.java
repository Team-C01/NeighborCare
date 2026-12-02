package it.unisa.neighborcare.unit.gestione_neighbor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import it.unisa.neighborcare.model.entity.Neighbor;
import it.unisa.neighborcare.model.entity.StatoNeighbor;

class NeighborStateTest {
    @Test
    void verificaNeighborInAttesa() {
        Neighbor neighbor = neighbor(StatoNeighbor.IN_ATTESA_DI_VERIFICA);

        assertTrue(neighbor.verifica());
        assertEquals(StatoNeighbor.VERIFICATO, neighbor.getStatoNeighbor());
    }

    @Test
    void verificaNonModificaNeighborGiaVerificato() {
        Neighbor neighbor = neighbor(StatoNeighbor.VERIFICATO);

        assertFalse(neighbor.verifica());
        assertEquals(StatoNeighbor.VERIFICATO, neighbor.getStatoNeighbor());
    }

    @Test
    void rifiutaNeighborInAttesa() {
        Neighbor neighbor = neighbor(StatoNeighbor.IN_ATTESA_DI_VERIFICA);

        assertTrue(neighbor.rifiuta());
        assertEquals(StatoNeighbor.RIFIUTATO, neighbor.getStatoNeighbor());
    }

    private static Neighbor neighbor(StatoNeighbor statoNeighbor) {
        Neighbor neighbor = new Neighbor();
        neighbor.setStatoNeighbor(statoNeighbor);
        return neighbor;
    }
}
