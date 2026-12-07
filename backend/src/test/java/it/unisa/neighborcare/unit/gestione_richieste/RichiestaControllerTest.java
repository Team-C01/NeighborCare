package it.unisa.neighborcare.unit.gestione_richieste;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.lang.reflect.RecordComponent;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.neighborcare.model.entity.Richiesta;
import it.unisa.neighborcare.model.entity.StatoRichiesta;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.controller.ErroreRichiestaDTO;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.controller.RichiestaDettaglioCompletoDTO;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.controller.RichiestaDettaglioParzialeDTO;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.controller.RichiestaDisponibileDTO;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.controller.RichiestaController;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.controller.RichiestaChatDTO;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.controller.RichiestaDTO;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.controller.RisultatoCreazioneRichiestaDTO;
import it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.dto.DatiRichiestaDTO;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.service.LimiteRichiesteRaggiuntoException;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.service.RichiestaService;

@ExtendWith(MockitoExtension.class)
class RichiestaControllerTest {
    @Mock
    private RichiestaService richiestaService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private RichiestaController richiestaController;

    @Test
    void creaRestituisceConfermaDiRichiestaInAttesa() {
        DatiRichiestaDTO dati = new DatiRichiestaDTO(
            "Ritiro spesa",
            "Ritiro di una spesa già preparata",
            "Via Roma 20, Salerno",
            "Via Verdi 15, Salerno",
            "23/05/2027",
            "23/05/2027",
            "10:00 - 11:00",
            "11:00 - 12:00"
        );
        Richiesta richiesta = richiesta("REQ-23052027-0099");
        when(richiestaService.creaRichiesta(dati, authentication)).thenReturn(richiesta);

        var risposta = richiestaController.crea(dati, authentication);

        assertEquals(HttpStatus.CREATED, risposta.getStatusCode());
        RisultatoCreazioneRichiestaDTO risultato = risposta.getBody();
        assertNotNull(risultato);
        assertEquals("REQ-23052027-0099", risultato.codiceRichiesta());
        assertEquals("IN_ATTESA", risultato.stato());
        assertEquals(
            "Richiesta REQ-23052027-0099 creata con successo",
            risultato.messaggio()
        );
        verify(richiestaService).creaRichiesta(dati, authentication);
    }

    @Test
    void mieRestituisceLeRichiesteNelFormatoDiPresentazione() {
        RichiestaDTO richiesta = new RichiestaDTO(
            1,
            "REQ-23052027-0099",
            "Ritiro spesa",
            "Ritiro di una spesa già preparata",
            "Via Roma 20, Salerno",
            "Via Verdi 15, Salerno",
            "Luca",
            "Bianchi",
            "IN_ATTESA"
        );
        when(richiestaService.ottieniRichiesteBeneficiario(authentication))
            .thenReturn(List.of(richiesta));

        List<RichiestaDTO> risposta = richiestaController.mie(authentication);

        assertEquals(1, risposta.size());
        assertEquals("REQ-23052027-0099", risposta.get(0).codiceRichiesta());
        assertEquals("Luca", risposta.get(0).nomeNeighbor());
        assertEquals("Bianchi", risposta.get(0).cognomeNeighbor());
        assertEquals("IN_ATTESA", risposta.get(0).stato());
        verify(richiestaService).ottieniRichiesteBeneficiario(authentication);
    }

    @Test
    void assegnateRestituisceRichiesteChatConCampiPubbliciLimitati() {
        Richiesta richiesta = richiesta("REQ-23052027-0099");
        when(richiestaService.ottieniRichiesteAssegnate(authentication))
            .thenReturn(List.of(richiesta));

        List<RichiestaChatDTO> risposta = richiestaController.assegnate(authentication);

        assertEquals(
            List.of(new RichiestaChatDTO(1, "REQ-23052027-0099", "IN_ATTESA")),
            risposta
        );
        verify(richiestaService).ottieniRichiesteAssegnate(authentication);
    }

    @Test
    void comunitaRestituisceLeRichiestePerIlMatching() {
        Richiesta richiesta = richiesta("REQ-23052027-0099");
        richiesta.setDataRitiro(LocalDateTime.of(2027, 5, 23, 10, 0));
        richiesta.setDataConsegna(LocalDateTime.of(2027, 5, 23, 11, 0));
        richiesta.setInizioFasciaRitiro(LocalDateTime.of(2027, 5, 23, 10, 0));
        richiesta.setFineFasciaRitiro(LocalDateTime.of(2027, 5, 23, 11, 0));
        when(richiestaService.ottieniRichiesteInAttesaDellaComunita(authentication))
            .thenReturn(List.of(richiesta));

        List<RichiestaDisponibileDTO> risposta = richiestaController.dellaComunita(authentication);

        assertEquals(1, risposta.size());
        assertEquals("REQ-23052027-0099", risposta.get(0).codiceRichiesta());
        assertEquals(LocalDateTime.of(2027, 5, 23, 10, 0), risposta.get(0).dataRitiro());
        assertEquals(LocalDateTime.of(2027, 5, 23, 11, 0), risposta.get(0).dataConsegna());
        assertEquals(LocalDateTime.of(2027, 5, 23, 10, 0), risposta.get(0).inizioFasciaRitiro());
        assertEquals(LocalDateTime.of(2027, 5, 23, 11, 0), risposta.get(0).fineFasciaRitiro());
        assertEquals("IN_ATTESA", risposta.get(0).stato());
        List<String> campiPubblici = Arrays.stream(RichiestaDisponibileDTO.class.getRecordComponents())
            .map(RecordComponent::getName)
            .toList();
        assertEquals(
            List.of(
                "idRichiesta",
                "codiceRichiesta",
                "tipologiaCommissione",
                "dataRitiro",
                "dataConsegna",
                "inizioFasciaRitiro",
                "fineFasciaRitiro",
                "inizioFasciaConsegna",
                "fineFasciaConsegna",
                "stato"
            ),
            campiPubblici
        );
        assertFalse(campiPubblici.contains("descrizione"));
        assertFalse(campiPubblici.contains("luogoRitiro"));
        assertFalse(campiPubblici.contains("luogoConsegna"));
        verify(richiestaService).ottieniRichiesteInAttesaDellaComunita(authentication);
    }

    @Test
    void dettagliParzialiDelegaAlServizioConRichiestaESessioneCorrenti() {
        RichiestaDettaglioParzialeDTO dettagli = new RichiestaDettaglioParzialeDTO(
            "REQ-23052027-0099",
            "Via Roma, Salerno",
            "Via Verdi, Salerno",
            LocalDateTime.of(2027, 5, 23, 11, 0),
            LocalDateTime.of(2027, 5, 23, 12, 0)
        );
        when(richiestaService.ottieniDettagliParziali(12, authentication)).thenReturn(dettagli);

        assertSame(dettagli, richiestaController.dettagliParziali(12, authentication));
        verify(richiestaService).ottieniDettagliParziali(12, authentication);
    }

    @Test
    void dettagliCompletiDelegaAlServizioConRichiestaESessioneCorrenti() {
        RichiestaDettaglioCompletoDTO dettagli = new RichiestaDettaglioCompletoDTO(
            "REQ-23052027-0099",
            "Ritiro spesa",
            "Ritiro di una spesa già preparata",
            "Via Roma 20, Salerno",
            "Via Verdi 15, Salerno",
            LocalDateTime.of(2027, 5, 23, 10, 0),
            LocalDateTime.of(2027, 5, 23, 10, 0),
            LocalDateTime.of(2027, 5, 23, 11, 0),
            LocalDateTime.of(2027, 5, 23, 11, 0),
            LocalDateTime.of(2027, 5, 23, 12, 0),
            "Ada",
            "Rossi"
        );
        when(richiestaService.ottieniDettagliCompleti(12, authentication)).thenReturn(dettagli);

        assertSame(dettagli, richiestaController.dettagliCompleti(12, authentication));
        verify(richiestaService).ottieniDettagliCompleti(12, authentication);
    }

    @Test
    void accettaDelegaAlServizioConRichiestaESessioneCorrenti() {
        RichiestaDettaglioCompletoDTO dettagli = new RichiestaDettaglioCompletoDTO(
            "REQ-23052027-0099",
            "Ritiro spesa",
            "Ritiro di una spesa già preparata",
            "Via Roma 20, Salerno",
            "Via Verdi 15, Salerno",
            LocalDateTime.of(2027, 5, 23, 10, 0),
            LocalDateTime.of(2027, 5, 23, 10, 0),
            LocalDateTime.of(2027, 5, 23, 11, 0),
            LocalDateTime.of(2027, 5, 23, 11, 0),
            LocalDateTime.of(2027, 5, 23, 12, 0),
            "Ada",
            "Rossi"
        );
        when(richiestaService.accettaRichiesta(12, authentication)).thenReturn(dettagli);

        assertSame(dettagli, richiestaController.accetta(12, authentication));
        verify(richiestaService).accettaRichiesta(12, authentication);
    }

    @Test
    void converteInputNonValidoInErroreClient() {
        var risposta = richiestaController.datiNonValidi(new IllegalArgumentException("Dati non validi"));

        assertEquals(HttpStatus.BAD_REQUEST, risposta.getStatusCode());
        ErroreRichiestaDTO errore = risposta.getBody();
        assertNotNull(errore);
        assertEquals("Dati non validi", errore.messaggio());
    }

    @Test
    void restituisceConflittoHttpQuandoIlContatoreRichiesteEEsaurito() throws Exception {
        when(richiestaService.creaRichiesta(any(DatiRichiestaDTO.class), any(Authentication.class)))
            .thenThrow(new LimiteRichiesteRaggiuntoException());
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(richiestaController).build();

        mockMvc.perform(post("/api/richieste")
                .principal(authentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "tipologiaCommissione": "Ritiro spesa",
                      "descrizione": "Ritiro di una spesa già preparata",
                      "luogoRitiro": "Via Roma 20, Salerno",
                      "luogoConsegna": "Via Verdi 15, Salerno",
                      "dataRitiro": "23/05/2027",
                      "dataConsegna": "23/05/2027",
                      "fasciaOrariaRitiro": "10:00 - 11:00",
                      "fasciaOrariaConsegna": "11:00 - 12:00"
                    }
                    """))
            .andExpect(status().isConflict())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.messaggio")
                .value("Limite massimo di richieste consentito raggiunto"));
    }

    @Test
    void TC_B_14_3_accettaAudioDellaDurataMassimaSenzaCreareRichieste() throws Exception {
        DatiRichiestaDTO anteprima = new DatiRichiestaDTO(
            "Ritiro spesa",
            "Ritiro di una spesa già preparata",
            "Via Roma 20, Salerno",
            "Via Verdi 15, Salerno",
            "23/05/2027",
            "23/05/2027",
            "10:00 - 11:00",
            "11:00 - 12:00"
        );
        when(richiestaService.anteprimaRichiestaConIA(any(byte[].class), same(authentication)))
            .thenReturn(anteprima);
        MockMultipartFile audio = new MockMultipartFile(
            "audio",
            "richiesta.webm",
            "audio/webm",
            new byte[] {1, 2, 3}
        );
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(richiestaController).build();

        mockMvc.perform(multipart("/api/richieste/ia")
                .file(audio)
                .param("durataSecondi", "120")
                .principal(authentication))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.tipologiaCommissione").value("Ritiro spesa"))
            .andExpect(jsonPath("$.luogoConsegna").value("Via Verdi 15, Salerno"));

        verify(richiestaService).anteprimaRichiestaConIA(any(byte[].class), same(authentication));
        verify(richiestaService, never()).creaRichiesta(any(DatiRichiestaDTO.class), same(authentication));
    }

    @Test
    void TC_B_14_3_rifiutaAudioOltreLaDurataMassimaSenzaElaborarlo() throws Exception {
        MockMultipartFile audio = new MockMultipartFile(
            "audio",
            "richiesta.webm",
            "audio/webm",
            new byte[] {1, 2, 3}
        );
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(richiestaController).build();

        for (String durata : List.of("-1", "0", "121", "135")) {
            mockMvc.perform(multipart("/api/richieste/ia")
                    .file(audio)
                    .param("durataSecondi", durata)
                    .principal(authentication))
                .andExpect(status().isBadRequest());
        }

        verify(richiestaService, never()).anteprimaRichiestaConIA(any(byte[].class), any());
        verify(richiestaService, never()).creaRichiesta(any(DatiRichiestaDTO.class), any());
    }

    @Test
    void accettaTuttiIFomatiAudioApprovatiSenzaPersistenza() throws Exception {
        DatiRichiestaDTO anteprima = new DatiRichiestaDTO(
            "Ritiro spesa",
            "Ritiro di una spesa già preparata",
            "Via Roma 20, Salerno",
            "Via Verdi 15, Salerno",
            "23/05/2027",
            "23/05/2027",
            "10:00 - 11:00",
            "11:00 - 12:00"
        );
        when(richiestaService.anteprimaRichiestaConIA(any(byte[].class), same(authentication)))
            .thenReturn(anteprima);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(richiestaController).build();

        for (String formato : List.of(
            "audio/webm",
            "audio/ogg",
            "audio/wav",
            "audio/mp4",
            "audio/mpeg"
        )) {
            MockMultipartFile audio = new MockMultipartFile(
                "audio",
                "richiesta",
                formato,
                new byte[] {1, 2, 3}
            );
            mockMvc.perform(multipart("/api/richieste/ia")
                    .file(audio)
                    .param("durataSecondi", "18")
                    .principal(authentication))
                .andExpect(status().isOk());
        }

        verify(richiestaService, org.mockito.Mockito.times(5))
            .anteprimaRichiestaConIA(any(byte[].class), same(authentication));
        verify(richiestaService, never()).creaRichiesta(any(DatiRichiestaDTO.class), same(authentication));
    }

    @Test
    void rifiutaFileAudioVuotoEFormatoNonAudioPrimaDiInvocareIlServizio() throws Exception {
        MockMultipartFile audioVuoto = new MockMultipartFile(
            "audio",
            "vuoto.webm",
            "audio/webm",
            new byte[0]
        );
        MockMultipartFile formatoNonValido = new MockMultipartFile(
            "audio",
            "richiesta.txt",
            "text/plain",
            new byte[] {1, 2, 3}
        );
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(richiestaController).build();

        mockMvc.perform(multipart("/api/richieste/ia")
                .file(audioVuoto)
                .param("durataSecondi", "18")
                .principal(authentication))
            .andExpect(status().isBadRequest());
        mockMvc.perform(multipart("/api/richieste/ia")
                .file(formatoNonValido)
                .param("durataSecondi", "18")
                .principal(authentication))
            .andExpect(status().isBadRequest());

        verify(richiestaService, never()).anteprimaRichiestaConIA(any(byte[].class), any());
    }

    @Test
    void rifiutaDurataAudioAssenteONonNumericaPrimaDiInvocareIlServizio() throws Exception {
        MockMultipartFile audio = new MockMultipartFile(
            "audio",
            "richiesta.webm",
            "audio/webm",
            new byte[] {1, 2, 3}
        );
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(richiestaController).build();

        mockMvc.perform(multipart("/api/richieste/ia")
                .file(audio)
                .principal(authentication))
            .andExpect(status().isBadRequest());
        mockMvc.perform(multipart("/api/richieste/ia")
                .file(audio)
                .param("durataSecondi", "non-numerica")
                .principal(authentication))
            .andExpect(status().isBadRequest());

        verify(richiestaService, never()).anteprimaRichiestaConIA(any(byte[].class), any());
    }

    @Test
    void mappaGliEsitiDiValidazioneEAIndisponibilitaDelServizioIA() throws Exception {
        MockMultipartFile audio = new MockMultipartFile(
            "audio",
            "richiesta.webm",
            "audio/webm",
            new byte[] {1, 2, 3}
        );
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(richiestaController).build();
        when(richiestaService.anteprimaRichiestaConIA(any(byte[].class), same(authentication)))
            .thenThrow(new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY));

        mockMvc.perform(multipart("/api/richieste/ia")
                .file(audio)
                .param("durataSecondi", "18")
                .principal(authentication))
            .andExpect(status().isUnprocessableEntity());

        doThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE))
            .when(richiestaService)
            .anteprimaRichiestaConIA(any(byte[].class), same(authentication));
        mockMvc.perform(multipart("/api/richieste/ia")
                .file(audio)
                .param("durataSecondi", "18")
                .principal(authentication))
            .andExpect(status().isServiceUnavailable());
    }

    @Test
    void rifiutaRichiesteNonAutorizzate() {
        assertEquals(HttpStatus.FORBIDDEN, richiestaController.nonAutorizzato().getStatusCode());
    }

    private static Richiesta richiesta(String codice) {
        Richiesta richiesta = new Richiesta();
        richiesta.setIdRichiesta(1);
        richiesta.setCodiceRichiesta(codice);
        richiesta.setTipologiaCommissione("Ritiro spesa");
        richiesta.setDescrizione("Ritiro di una spesa già preparata");
        richiesta.setLuogoRitiro("Via Roma 20, Salerno");
        richiesta.setLuogoConsegna("Via Verdi 15, Salerno");
        richiesta.setStato(StatoRichiesta.IN_ATTESA);
        return richiesta;
    }
}
