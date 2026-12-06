package it.unisa.neighborcare.unit.gestione_comunita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import it.unisa.neighborcare.model.dao.ComunitaDAO;
import it.unisa.neighborcare.model.entity.ComunitaConCoordinatore;
import it.unisa.neighborcare.sottosistemi.gestione_comunita.service.RicercaComunitaService;

@ExtendWith(MockitoExtension.class)
class RicercaComunitaServiceTest {
    @Mock
    private ComunitaDAO comunitaDAO;

    private RicercaComunitaService ricercaComunitaService;

    @BeforeEach
    void inizializza() {
        ricercaComunitaService = new RicercaComunitaService(comunitaDAO);
    }

    @Test
    void queryNullaVuotaOSoloSpaziNonInterroganoIlDao() {
        assertTrue(ricercaComunitaService.cerca(null).isEmpty());
        assertTrue(ricercaComunitaService.cerca("").isEmpty());
        assertTrue(ricercaComunitaService.cerca("   \t ").isEmpty());

        verifyNoInteractions(comunitaDAO);
    }

    @Test
    void normalizzaGliSpaziESeparaLaQueryInParole() {
        when(comunitaDAO.cercaPerParole(List.of("salerno", "centro")))
            .thenReturn(List.of());

        assertTrue(ricercaComunitaService.cerca("  salerno   centro  ").isEmpty());

        verify(comunitaDAO).cercaPerParole(List.of("salerno", "centro"));
    }

    @Test
    void inoltraLeQueryDiUnaParolaERestituisceIRisultatiDelDao() {
        List<ComunitaConCoordinatore> risultati = List.of(
            new ComunitaConCoordinatore(42, "Salerno", "Ada", "Rossi")
        );
        when(comunitaDAO.cercaPerParole(List.of("Salerno"))).thenReturn(risultati);

        assertEquals(risultati, ricercaComunitaService.cerca("Salerno"));

        verify(comunitaDAO).cercaPerParole(List.of("Salerno"));
    }

    @Test
    void rifiutaQueryOltreIlLimiteConsentito() {
        assertThrows(
            RuntimeException.class,
            () -> ricercaComunitaService.cerca("x".repeat(101))
        );

        verifyNoInteractions(comunitaDAO);
    }
}
