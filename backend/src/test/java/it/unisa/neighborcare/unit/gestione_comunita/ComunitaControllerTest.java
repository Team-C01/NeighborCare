package it.unisa.neighborcare.unit.gestione_comunita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import it.unisa.neighborcare.model.entity.ComunitaConCoordinatore;
import it.unisa.neighborcare.sottosistemi.gestione_comunita.controller.ComunitaController;
import it.unisa.neighborcare.sottosistemi.gestione_comunita.controller.ComunitaRicercaDTO;
import it.unisa.neighborcare.sottosistemi.gestione_comunita.service.RicercaComunitaService;

@ExtendWith(MockitoExtension.class)
class ComunitaControllerTest {
    @Mock
    private RicercaComunitaService ricercaComunitaService;

    @InjectMocks
    private ComunitaController comunitaController;

    @Test
    void trasformaIRisultatiInDtoPreservandoComunitaECoordinatore() {
        ComunitaConCoordinatore comunita =
            new ComunitaConCoordinatore(42, "Salerno", "Ada", "Rossi");
        when(ricercaComunitaService.cerca("salerno")).thenReturn(List.of(comunita));

        List<ComunitaRicercaDTO> risultati = comunitaController.cerca("salerno");

        assertEquals(
            List.of(new ComunitaRicercaDTO(42, "Salerno", "Ada", "Rossi")),
            risultati
        );
        verify(ricercaComunitaService).cerca("salerno");
    }

    @Test
    void restituisceUnaListaVuotaQuandoLaRicercaNonTrovaComunita() {
        when(ricercaComunitaService.cerca("inesistente")).thenReturn(List.of());

        assertEquals(List.of(), comunitaController.cerca("inesistente"));

        verify(ricercaComunitaService).cerca("inesistente");
    }
}
