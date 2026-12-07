package it.unisa.neighborcare.unit.gestione_neighbor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import it.unisa.neighborcare.model.dao.NeighborDAO;
import it.unisa.neighborcare.model.dao.RichiestaDAO;
import it.unisa.neighborcare.model.entity.Neighbor;
import it.unisa.neighborcare.model.entity.StatoNeighbor;
import it.unisa.neighborcare.model.entity.UtenteRegistrato;
import it.unisa.neighborcare.sottosistemi.gestione_neighbor.service.NeighborService;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.NotificaService;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.controller.RegistrazioneBeneficiarioDTO;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.RegistrazioneService;

@ExtendWith(MockitoExtension.class)
class RegistrazioneNeighborServiceTest {
    private static final int DIMENSIONE_MASSIMA_DOCUMENTO = 5 * 1024 * 1024;
    private static final String DOCUMENTO_VALIDO = "Carta d'Identità Elettronica";
    private static final String CODICE_DOCUMENTO_VALIDO = "AB12345CD";

    @Mock
    private NeighborDAO neighborDAO;

    @Mock
    private RichiestaDAO richiestaDAO;

    @Mock
    private NotificaService notificaService;

    @Mock
    private RegistrazioneService registrazioneService;

    @InjectMocks
    private NeighborService neighborService;

    @Test
    void registraIValoriConsentitiEGeneraCodiciSenzaTroncareGliId() {
        when(registrazioneService.creaUtenteRegistrato(any(RegistrazioneBeneficiarioDTO.class)))
            .thenReturn(utenteConId(4), utenteConId(10000), utenteConId(12));
        List<String> tipi = List.of(
            "Carta d'Identità Elettronica",
            "Carta d'Identità Cartacea",
            "Patente di Guida"
        );
        List<String> codici = List.of("AB12345CD", "AB1234567", "AB1234567C");
        List<Integer> idUtenti = List.of(4, 10000, 12);
        byte[] pdf = pdfDiDimensione(DIMENSIONE_MASSIMA_DOCUMENTO);
        assertEquals(DIMENSIONE_MASSIMA_DOCUMENTO, pdf.length);
        String pdfTestuale = new String(pdf, StandardCharsets.US_ASCII);
        assertEquals("%%EOF\n", pdfTestuale.substring(pdfTestuale.length() - 6));
        int offsetDichiarato = Integer.parseInt(
            pdfTestuale.substring(pdfTestuale.lastIndexOf("startxref\n") + 10)
                .split("\n", 2)[0]
        );
        assertEquals(offsetDichiarato, pdfTestuale.indexOf("xref\n"));

        for (int indice = 0; indice < tipi.size(); indice++) {
            neighborService.registra(
                datiUtente(LocalDate.of(1900, 1, 1)),
                tipi.get(indice),
                codici.get(indice),
                pdf
            );
        }

        ArgumentCaptor<Neighbor> neighborCaptor = ArgumentCaptor.forClass(Neighbor.class);
        verify(neighborDAO, org.mockito.Mockito.times(3))
            .inserisciConUtenteEsistente(neighborCaptor.capture());
        List<Neighbor> neighbors = neighborCaptor.getAllValues();
        assertEquals("NB0004", neighbors.get(0).getCodiceNeighbor());
        assertEquals("NB10000", neighbors.get(1).getCodiceNeighbor());
        assertEquals("NB0012", neighbors.get(2).getCodiceNeighbor());
        for (int indice = 0; indice < neighbors.size(); indice++) {
            assertEquals(idUtenti.get(indice), neighbors.get(indice).getIdUtente());
            assertEquals(tipi.get(indice), neighbors.get(indice).getTipoDocumento());
            assertEquals(codici.get(indice), neighbors.get(indice).getCodiceDocumento());
            assertEquals(pdf.length, neighbors.get(indice).getImmagineDocumento().length);
            assertEquals(StatoNeighbor.IN_ATTESA_DI_VERIFICA, neighbors.get(indice).getStatoNeighbor());
        }
    }

    @Test
    void rifiutaUnCodiceDocumentoCheNonCorrispondeAlTipo() {
        assertThrows(
            RuntimeException.class,
            () -> neighborService.registra(
                datiUtente(LocalDate.of(1990, 1, 1)),
                DOCUMENTO_VALIDO,
                "AB1234567",
                pdfDiDimensione(1024)
            )
        );
        assertThrows(
            RuntimeException.class,
            () -> neighborService.registra(
                datiUtente(LocalDate.of(1990, 1, 1)),
                "Carta d'Identità Cartacea",
                "AB12345CD",
                pdfDiDimensione(1024)
            )
        );
        assertThrows(
            RuntimeException.class,
            () -> neighborService.registra(
                datiUtente(LocalDate.of(1990, 1, 1)),
                "Patente di Guida",
                "AB1234567",
                pdfDiDimensione(1024)
            )
        );
        assertThrows(
            RuntimeException.class,
            () -> neighborService.registra(
                datiUtente(LocalDate.of(1990, 1, 1)),
                DOCUMENTO_VALIDO,
                "",
                pdfDiDimensione(1024)
            )
        );
        assertThrows(
            RuntimeException.class,
            () -> neighborService.registra(
                datiUtente(LocalDate.of(1990, 1, 1)),
                "Documento non ammesso",
                CODICE_DOCUMENTO_VALIDO,
                pdfDiDimensione(1024)
            )
        );

        verify(neighborDAO, never()).inserisciConUtenteEsistente(any(Neighbor.class));
    }

    @Test
    void rifiutaDateFuoriDaiLimitiAmmessi() {
        assertThrows(
            RuntimeException.class,
            () -> neighborService.registra(
                datiUtente(LocalDate.of(1899, 12, 31)),
                DOCUMENTO_VALIDO,
                CODICE_DOCUMENTO_VALIDO,
                pdfDiDimensione(1024)
            )
        );
        assertThrows(
            RuntimeException.class,
            () -> neighborService.registra(
                datiUtente(LocalDate.now().minusYears(18).plusDays(1)),
                DOCUMENTO_VALIDO,
                CODICE_DOCUMENTO_VALIDO,
                pdfDiDimensione(1024)
            )
        );

        verify(neighborDAO, never()).inserisciConUtenteEsistente(any(Neighbor.class));
    }

    @Test
    void accettaLaDataMassimaCheGarantisceDiciottoAnni() {
        when(registrazioneService.creaUtenteRegistrato(any(RegistrazioneBeneficiarioDTO.class)))
            .thenReturn(utenteConId(12));

        neighborService.registra(
            datiUtente(LocalDate.now().minusYears(18)),
            DOCUMENTO_VALIDO,
            CODICE_DOCUMENTO_VALIDO,
            pdfDiDimensione(1024)
        );

        verify(neighborDAO).inserisciConUtenteEsistente(any(Neighbor.class));
    }

    @Test
    void rifiutaFileNonPdfAssentiEOltreIlLimite() {
        assertThrows(
            RuntimeException.class,
            () -> neighborService.registra(
                datiUtente(LocalDate.of(1990, 1, 1)),
                DOCUMENTO_VALIDO,
                CODICE_DOCUMENTO_VALIDO,
                "contenuto non PDF".getBytes(StandardCharsets.UTF_8)
            )
        );
        assertThrows(
            RuntimeException.class,
            () -> neighborService.registra(
                datiUtente(LocalDate.of(1990, 1, 1)),
                DOCUMENTO_VALIDO,
                CODICE_DOCUMENTO_VALIDO,
                null
            )
        );
        assertThrows(
            RuntimeException.class,
            () -> neighborService.registra(
                datiUtente(LocalDate.of(1990, 1, 1)),
                DOCUMENTO_VALIDO,
                CODICE_DOCUMENTO_VALIDO,
                pdfDiDimensione(DIMENSIONE_MASSIMA_DOCUMENTO + 1)
            )
        );

        verify(neighborDAO, never()).inserisciConUtenteEsistente(any(Neighbor.class));
    }

    private static RegistrazioneBeneficiarioDTO datiUtente(LocalDate dataNascita) {
        return new RegistrazioneBeneficiarioDTO(
            "Ada",
            "Rossi",
            dataNascita,
            "Via Roma 1, Salerno",
            "neighbor@example.test",
            "Sicura-2026!",
            42
        );
    }

    private static UtenteRegistrato utenteConId(int idUtente) {
        UtenteRegistrato utente = new UtenteRegistrato();
        utente.setIdUtente(idUtente);
        return utente;
    }

    private static byte[] pdfDiDimensione(int dimensione) {
        String header = "%PDF-1.4\n";
        String objectCatalogo = "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n";
        String objectPagine = "2 0 obj\n<< /Type /Pages /Kids [] /Count 0 >>\nendobj\n";
        int offsetCatalogo = header.getBytes(StandardCharsets.US_ASCII).length;
        int offsetPagine = offsetCatalogo
            + objectCatalogo.getBytes(StandardCharsets.US_ASCII).length;
        String oggetti = header + objectCatalogo + objectPagine;
        int dimensioneOggetti = oggetti.getBytes(StandardCharsets.US_ASCII).length;
        int padding = 0;
        for (int tentativo = 0; tentativo < 5; tentativo++) {
            int offsetXref = dimensioneOggetti + padding;
            String xref = "xref\n0 3\n"
                + "0000000000 65535 f \n"
                + String.format(Locale.ROOT, "%010d 00000 n \n", offsetCatalogo)
                + String.format(Locale.ROOT, "%010d 00000 n \n", offsetPagine);
            String trailer = "trailer\n<< /Size 3 /Root 1 0 R >>\nstartxref\n"
                + offsetXref
                + "\n%%EOF\n";
            String coda = xref + trailer;
            int nuovaDimensionePadding = dimensione
                - dimensioneOggetti
                - coda.getBytes(StandardCharsets.US_ASCII).length;
            if (nuovaDimensionePadding == padding) {
                if (padding < 0) {
                    throw new IllegalArgumentException("La dimensione richiesta è troppo piccola");
                }
                return (oggetti + " ".repeat(padding) + coda)
                    .getBytes(StandardCharsets.US_ASCII);
            }
            padding = nuovaDimensionePadding;
        }
        throw new IllegalStateException("Impossibile calcolare il padding del PDF");
    }
}
