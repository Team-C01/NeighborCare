package it.unisa.neighborcare.unit.gestione_neighbor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import it.unisa.neighborcare.sottosistemi.gestione_neighbor.controller.ProfiloNeighborDTO;

class ProfiloNeighborDTOTest {
    @Test
    void confrontaIlContenutoDegliArrayEGestisceIConfrontiNulli() {
        ProfiloNeighborDTO primo = profilo(new byte[] {1, 2, 3});
        ProfiloNeighborDTO uguale = profilo(new byte[] {1, 2, 3});
        ProfiloNeighborDTO diverso = profilo(new byte[] {1, 2, 4});

        assertTrue(primo.equals(primo));
        assertEquals(primo, uguale);
        assertEquals(primo.hashCode(), uguale.hashCode());
        assertNotEquals(primo, diverso);
        assertNotEquals(primo.hashCode(), diverso.hashCode());
        assertNotEquals(primo, null);
        assertNotEquals(primo, "profilo");

        ProfiloNeighborDTO senzaImmagine = profilo(null);
        assertEquals(senzaImmagine, profilo(null));
        assertEquals(senzaImmagine.hashCode(), profilo(null).hashCode());
        assertNotEquals(primo, senzaImmagine);
    }

    @Test
    void rappresentazioneTestualeDescriveLImmagineSenzaEsporneIByte() {
        ProfiloNeighborDTO conImmagine = profilo(new byte[] {11, 22});
        ProfiloNeighborDTO conImmagineUguale = profilo(new byte[] {11, 22});
        ProfiloNeighborDTO conImmagineDiversa = profilo(new byte[] {11, 23});
        ProfiloNeighborDTO senzaImmagine = profilo(null);

        String rappresentazione = conImmagine.toString();

        assertNotNull(rappresentazione);
        assertEquals(rappresentazione, conImmagineUguale.toString());
        assertNotEquals(rappresentazione, conImmagineDiversa.toString());
        assertTrue(rappresentazione.contains("immagineDocumento"));
        assertFalse(rappresentazione.contains("[11, 22]"));
        assertNotEquals(rappresentazione, senzaImmagine.toString());
    }

    private static ProfiloNeighborDTO profilo(byte[] immagineDocumento) {
        return new ProfiloNeighborDTO(
            "NB0012",
            "Ada",
            "Rossi",
            LocalDate.of(1980, 4, 12),
            "Via di prova 1",
            "ada@example.test",
            "Carta di identita",
            "DOC-SINTETICO",
            immagineDocumento
        );
    }
}
