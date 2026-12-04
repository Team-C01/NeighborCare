package it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.service;

import java.nio.charset.StandardCharsets;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.stereotype.Component;

import it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.dto.DatiRichiestaDTO;

@Component
public class ExternalIAAdapter implements IAService {
    private final ExternalIAServiceAPI externalClient;
    private final ObjectMapper objectMapper;

    public ExternalIAAdapter(ExternalIAServiceAPI externalClient, ObjectMapper objectMapper) {
        this.externalClient = externalClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public DatiRichiestaDTO inviaAudio(byte[] audio) {
        RawIAResponse risposta = externalClient.processAudio(new AudioPayload(audio, rilevaMimeType(audio)));
        try {
            JsonNode dati = objectMapper.readTree(risposta.contenuto());
            if (dati == null || !dati.isObject()) {
                throw new DatiIAInvalidiException();
            }
            return new DatiRichiestaDTO(
                testo(dati, "tipologiaCommissione"),
                testo(dati, "descrizione"),
                testo(dati, "luogoRitiro"),
                testo(dati, "luogoConsegna"),
                testo(dati, "dataRitiro"),
                testo(dati, "dataConsegna"),
                testo(dati, "fasciaOrariaRitiro"),
                testo(dati, "fasciaOrariaConsegna")
            );
        } catch (JsonProcessingException errore) {
            throw new DatiIAInvalidiException(errore);
        }
    }

    private String rilevaMimeType(byte[] audio) {
        if (audio.length >= 4
            && (audio[0] & 0xff) == 0x1a
            && (audio[1] & 0xff) == 0x45
            && (audio[2] & 0xff) == 0xdf
            && (audio[3] & 0xff) == 0xa3) {
            return "audio/webm";
        }
        if (audio.length >= 4 && new String(audio, 0, 4, StandardCharsets.US_ASCII).equals("OggS")) {
            return "audio/ogg";
        }
        if (audio.length >= 12
            && new String(audio, 0, 4, StandardCharsets.US_ASCII).equals("RIFF")
            && new String(audio, 8, 4, StandardCharsets.US_ASCII).equals("WAVE")) {
            return "audio/wav";
        }
        if (audio.length >= 8
            && new String(audio, 4, 4, StandardCharsets.US_ASCII).equals("ftyp")) {
            return "audio/mp4";
        }
        if ((audio.length >= 3 && new String(audio, 0, 3, StandardCharsets.US_ASCII).equals("ID3"))
            || (audio.length >= 2 && (audio[0] & 0xff) == 0xff && (audio[1] & 0xe0) == 0xe0)) {
            return "audio/mpeg";
        }
        throw new DatiIAInvalidiException();
    }

    private String testo(JsonNode dati, String campo) {
        JsonNode valore = dati.get(campo);
        return valore == null || valore.isNull() || !valore.isValueNode() ? null : valore.asText();
    }
}
