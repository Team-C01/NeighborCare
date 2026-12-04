package it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.service;

import java.util.Arrays;
import java.util.Objects;

public record AudioPayload(byte[] audio, String mimeType) {
    @Override
    public boolean equals(Object other) {
        return this == other
                || other instanceof AudioPayload payload
                && Arrays.equals(audio, payload.audio)
                && Objects.equals(mimeType, payload.mimeType);
    }

    @Override
    public int hashCode() {
        return Objects.hash(Arrays.hashCode(audio), mimeType);
    }

    @Override
    public String toString() {
        return "AudioPayload[audio=" + Arrays.toString(audio) + ", mimeType=" + mimeType + "]";
    }
}
