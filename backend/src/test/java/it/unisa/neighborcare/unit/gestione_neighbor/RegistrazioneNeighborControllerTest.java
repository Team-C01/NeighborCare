package it.unisa.neighborcare.unit.gestione_neighbor;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import it.unisa.neighborcare.sottosistemi.gestione_neighbor.controller.RegistrazioneNeighborController;
import it.unisa.neighborcare.sottosistemi.gestione_neighbor.service.NeighborService;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.controller.RegistrazioneBeneficiarioDTO;

@ExtendWith(MockitoExtension.class)
class RegistrazioneNeighborControllerTest {
    private static final String TIPO_DOCUMENTO = "Carta d'Identità Elettronica";
    private static final String CODICE_DOCUMENTO = "AB12345CD";
    private static final byte[] CONTENUTO_PDF =
        "%PDF-1.7\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);

    @Mock
    private NeighborService neighborService;

    private MockMvc mockMvc;

    @BeforeEach
    void configuraController() {
        mockMvc = MockMvcBuilders
            .standaloneSetup(new RegistrazioneNeighborController(neighborService))
            .build();
    }

    @Test
    void riceveITuttiICampiEIlFileDallaRichiestaMultipart() throws Exception {
        MockMultipartFile documento = documento("documento.pdf");

        mockMvc.perform(richiesta(documento))
            .andExpect(status().isNoContent());

        ArgumentCaptor<RegistrazioneBeneficiarioDTO> datiCaptor =
            ArgumentCaptor.forClass(RegistrazioneBeneficiarioDTO.class);
        ArgumentCaptor<byte[]> fileCaptor = ArgumentCaptor.forClass(byte[].class);
        verify(neighborService).registra(
            datiCaptor.capture(),
            eq(TIPO_DOCUMENTO),
            eq(CODICE_DOCUMENTO),
            fileCaptor.capture()
        );
        assertEquals(
            new RegistrazioneBeneficiarioDTO(
                "Ada",
                "Rossi",
                LocalDate.of(1990, 1, 1),
                "Via Roma 1, Salerno",
                "neighbor@example.test",
                "Sicura-2026!",
                42
            ),
            datiCaptor.getValue()
        );
        assertArrayEquals(CONTENUTO_PDF, fileCaptor.getValue());
    }

    @Test
    void rifiutaRichiesteMultipartConPiuDiUnDocumento() throws Exception {
        mockMvc.perform(richiesta(documento("primo.pdf"), documento("secondo.pdf")))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(neighborService);
    }

    private static MockMultipartFile documento(String nome) {
        return new MockMultipartFile(
            "immagineDocumento",
            nome,
            "application/pdf",
            Arrays.copyOf(CONTENUTO_PDF, CONTENUTO_PDF.length)
        );
    }

    private static MockMultipartHttpServletRequestBuilder richiesta(
        MockMultipartFile... documenti
    ) {
        MockMultipartHttpServletRequestBuilder richiesta =
            multipart("/api/auth/registrazione");
        for (MockMultipartFile documento : documenti) {
            richiesta.file(documento);
        }
        return richiesta
            .param("nome", "Ada")
            .param("cognome", "Rossi")
            .param("dataNascita", "1990-01-01")
            .param("indirizzo", "Via Roma 1, Salerno")
            .param("email", "neighbor@example.test")
            .param("password", "Sicura-2026!")
            .param("idComunita", "42")
            .param("tipoDocumento", TIPO_DOCUMENTO)
            .param("codiceDocumento", CODICE_DOCUMENTO);
    }
}
