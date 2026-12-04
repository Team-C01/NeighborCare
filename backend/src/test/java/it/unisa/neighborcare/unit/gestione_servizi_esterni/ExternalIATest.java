package it.unisa.neighborcare.unit.gestione_servizi_esterni;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.web.client.RestClient;

import it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.dto.DatiRichiestaDTO;
import it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.service.AudioPayload;
import it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.service.DatiIAInvalidiException;
import it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.service.ExternalIAAdapter;
import it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.service.ExternalIAServiceAPI;
import it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.service.IAServiceNonDisponibileException;
import it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.service.RawIAResponse;

import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class ExternalIATest {
    private static final byte[] AUDIO_OGG_VALIDO = {'O', 'g', 'g', 'S', 1, 2, 3};
    private static final String DTO_JSON = """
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
        """;

    @Mock
    private ExternalIAServiceAPI externalClient;

    @Test
    void adapterMappaLaRispostaJSONNelDTOEDeligAlaAPI() {
        byte[] audio = AUDIO_OGG_VALIDO;
        when(externalClient.processAudio(any(AudioPayload.class)))
            .thenReturn(new RawIAResponse(DTO_JSON));
        ExternalIAAdapter adapter = new ExternalIAAdapter(
            externalClient,
            JsonMapper.builder().build()
        );

        DatiRichiestaDTO dati = adapter.inviaAudio(audio);

        assertEquals("Ritiro spesa", dati.tipologiaCommissione());
        assertEquals("Ritiro di una spesa già preparata", dati.descrizione());
        assertEquals("Via Roma 20, Salerno", dati.luogoRitiro());
        assertEquals("Via Verdi 15, Salerno", dati.luogoConsegna());
        assertEquals("23/05/2027", dati.dataRitiro());
        assertEquals("23/05/2027", dati.dataConsegna());
        assertEquals("10:00 - 11:00", dati.fasciaOrariaRitiro());
        assertEquals("11:00 - 12:00", dati.fasciaOrariaConsegna());

        var audioInoltrato = ArgumentCaptor.forClass(AudioPayload.class);
        verify(externalClient).processAudio(audioInoltrato.capture());
        assertSame(audio, audioInoltrato.getValue().audio());
    }

    @Test
    void adapterRilevaIFormatiAudioPrevistiDallaRichiesta() {
        when(externalClient.processAudio(any(AudioPayload.class)))
            .thenReturn(new RawIAResponse(DTO_JSON));
        ExternalIAAdapter adapter = new ExternalIAAdapter(
            externalClient,
            JsonMapper.builder().build()
        );
        byte[][] intestazioni = {
            {0x1a, 0x45, (byte) 0xdf, (byte) 0xa3},
            {'O', 'g', 'g', 'S'},
            {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'A', 'V', 'E'},
            {0, 0, 0, 0, 'f', 't', 'y', 'p'},
            {'I', 'D', '3'}
        };
        String[] tipi = {
            "audio/webm",
            "audio/ogg",
            "audio/wav",
            "audio/mp4",
            "audio/mpeg"
        };

        for (byte[] intestazione : intestazioni) {
            adapter.inviaAudio(intestazione);
        }

        var audioInoltrati = ArgumentCaptor.forClass(AudioPayload.class);
        verify(externalClient, org.mockito.Mockito.times(intestazioni.length))
            .processAudio(audioInoltrati.capture());
        assertEquals(
            java.util.List.of(tipi),
            audioInoltrati.getAllValues().stream().map(AudioPayload::mimeType).toList()
        );
    }

    @Test
    void adapterRifiutaJSONNonInterpretabile() {
        when(externalClient.processAudio(any(AudioPayload.class)))
            .thenReturn(new RawIAResponse("{ JSON malformato"));
        ExternalIAAdapter adapter = new ExternalIAAdapter(
            externalClient,
            JsonMapper.builder().build()
        );

        assertThrows(DatiIAInvalidiException.class, () -> adapter.inviaAudio(AUDIO_OGG_VALIDO));
    }

    @Test
    void adapterRifiutaCampiObbligatoriMancantiONonTestuali() {
        when(externalClient.processAudio(any(AudioPayload.class)))
            .thenReturn(new RawIAResponse("{}"));
        ExternalIAAdapter adapter = new ExternalIAAdapter(
            externalClient,
            JsonMapper.builder().build()
        );

        DatiRichiestaDTO datiMancanti = adapter.inviaAudio(AUDIO_OGG_VALIDO);

        assertNull(datiMancanti.tipologiaCommissione());
        assertNull(datiMancanti.descrizione());
        assertNull(datiMancanti.luogoRitiro());
        assertNull(datiMancanti.luogoConsegna());
        assertNull(datiMancanti.dataRitiro());
        assertNull(datiMancanti.dataConsegna());
        assertNull(datiMancanti.fasciaOrariaRitiro());
        assertNull(datiMancanti.fasciaOrariaConsegna());

        when(externalClient.processAudio(any(AudioPayload.class)))
            .thenReturn(new RawIAResponse("""
                {
                  "tipologiaCommissione": [],
                  "descrizione": "Ritiro di una spesa già preparata",
                  "luogoRitiro": "Via Roma 20, Salerno",
                  "luogoConsegna": "Via Verdi 15, Salerno",
                  "dataRitiro": "23/05/2027",
                  "dataConsegna": "23/05/2027",
                  "fasciaOrariaRitiro": "10:00 - 11:00",
                  "fasciaOrariaConsegna": "11:00 - 12:00"
                }
                """));

        DatiRichiestaDTO datiNonTestuali = adapter.inviaAudio(AUDIO_OGG_VALIDO);

        assertNull(datiNonTestuali.tipologiaCommissione());
        assertEquals("Ritiro di una spesa già preparata", datiNonTestuali.descrizione());

        for (String contenuto : new String[] {"[]", "\"solo testo\""}) {
            when(externalClient.processAudio(any(AudioPayload.class)))
                .thenReturn(new RawIAResponse(contenuto));

            assertThrows(
                DatiIAInvalidiException.class,
                () -> adapter.inviaAudio(AUDIO_OGG_VALIDO)
            );
        }
    }

    @Test
    void apiConConfigurazioneAssenteNonContattaIlProvider() {
        ExternalIAServiceAPI api = new ExternalIAServiceAPI("", "gemini-test");

        assertThrows(
            IAServiceNonDisponibileException.class,
            () -> api.processAudio(new AudioPayload(new byte[] {1}, "audio/webm"))
        );
    }

    @Test
    void apiTraduceUnErroreHTTPInServizioNonDisponibile() {
        ExternalIAServiceAPI api = apiConServerMockato(withServerError());

        assertThrows(
            IAServiceNonDisponibileException.class,
            () -> api.processAudio(new AudioPayload(new byte[] {1}, "audio/webm"))
        );
        server.verify();
    }

    @Test
    void apiTraduceUnTimeoutInServizioNonDisponibile() {
        ExternalIAServiceAPI api = apiConServerMockato(
            withException(new IOException("timeout sintetico"))
        );

        assertThrows(
            IAServiceNonDisponibileException.class,
            () -> api.processAudio(new AudioPayload(new byte[] {1}, "audio/webm"))
        );
        server.verify();
    }

    @Test
    void apiConverteLaRispostaGeminiInContenutoTestuale() throws Exception {
        String contenutoGemini = """
            {"candidates":[{"content":{"parts":[{"text":%s}]}}]}
            """.formatted(JsonMapper.builder().build().writeValueAsString(DTO_JSON));
        ExternalIAServiceAPI api = apiConRisposta(contenutoGemini);

        RawIAResponse risposta = api.processAudio(
            new AudioPayload(new byte[] {1, 2, 3}, "audio/webm")
        );

        assertEquals(DTO_JSON, risposta.contenuto());
        server.verify();
    }

    @Test
    void recordAudioPayloadRawResponseEdEccezioniEspongonoIValoriECause() {
        byte[] audio = {4, 5};
        AudioPayload payload = new AudioPayload(audio, "audio/ogg");
        RawIAResponse risposta = new RawIAResponse("contenuto sintetico");
        IOException causa = new IOException("timeout sintetico");

        assertSame(audio, payload.audio());
        assertEquals("audio/ogg", payload.mimeType());
        assertEquals("contenuto sintetico", risposta.contenuto());

        DatiIAInvalidiException datiInvalidi = new DatiIAInvalidiException(causa);
        IAServiceNonDisponibileException servizioNonDisponibile =
            new IAServiceNonDisponibileException(causa);
        assertEquals(
            "L'audio non ha prodotto dati interpretabili",
            new DatiIAInvalidiException().getMessage()
        );
        assertEquals(
            "Servizio di elaborazione IA non disponibile",
            new IAServiceNonDisponibileException().getMessage()
        );
        assertEquals("L'audio non ha prodotto dati interpretabili", datiInvalidi.getMessage());
        assertSame(causa, datiInvalidi.getCause());
        assertEquals("Servizio di elaborazione IA non disponibile", servizioNonDisponibile.getMessage());
        assertSame(causa, servizioNonDisponibile.getCause());
    }

    private MockRestServiceServer server;

    private ExternalIAServiceAPI apiConServerMockato(ResponseCreator risposta) {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(org.hamcrest.Matchers.containsString("generativelanguage.googleapis.com")))
            .andRespond(risposta);
        ExternalIAServiceAPI api = new ExternalIAServiceAPI("synthetic-test-key", "gemini-test");
        ReflectionTestUtils.setField(api, "restClient", builder.build());
        return api;
    }

    private ExternalIAServiceAPI apiConRisposta(String corpo) {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(org.hamcrest.Matchers.containsString("generativelanguage.googleapis.com")))
            .andRespond(withSuccess(corpo, MediaType.APPLICATION_JSON));
        ExternalIAServiceAPI api = new ExternalIAServiceAPI("synthetic-test-key", "gemini-test");
        ReflectionTestUtils.setField(api, "restClient", builder.build());
        return api;
    }
}
