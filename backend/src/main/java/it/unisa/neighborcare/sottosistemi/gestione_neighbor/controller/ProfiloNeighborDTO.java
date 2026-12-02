package it.unisa.neighborcare.sottosistemi.gestione_neighbor.controller;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Objects;

public record ProfiloNeighborDTO(
    String codiceNeighbor,
    String nome,
    String cognome,
    LocalDate dataNascita,
    String indirizzo,
    String email,
    String tipoDocumento,
    String codiceDocumento,
    byte[] immagineDocumento
) {
    @Override
    public boolean equals(Object oggetto) {
        if (this == oggetto) {
            return true;
        }
        if (!(oggetto instanceof ProfiloNeighborDTO altro)) {
            return false;
        }
        return Objects.equals(codiceNeighbor, altro.codiceNeighbor)
            && Objects.equals(nome, altro.nome)
            && Objects.equals(cognome, altro.cognome)
            && Objects.equals(dataNascita, altro.dataNascita)
            && Objects.equals(indirizzo, altro.indirizzo)
            && Objects.equals(email, altro.email)
            && Objects.equals(tipoDocumento, altro.tipoDocumento)
            && Objects.equals(codiceDocumento, altro.codiceDocumento)
            && Arrays.equals(immagineDocumento, altro.immagineDocumento);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
            codiceNeighbor,
            nome,
            cognome,
            dataNascita,
            indirizzo,
            email,
            tipoDocumento,
            codiceDocumento,
            Arrays.hashCode(immagineDocumento)
        );
    }

    @Override
    public String toString() {
        return "ProfiloNeighborDTO["
            + "codiceNeighbor=" + codiceNeighbor
            + ", nome=" + nome
            + ", cognome=" + cognome
            + ", dataNascita=" + dataNascita
            + ", indirizzo=" + indirizzo
            + ", email=" + email
            + ", tipoDocumento=" + tipoDocumento
            + ", codiceDocumento=" + codiceDocumento
            + ", immagineDocumento=" + (immagineDocumento == null
                ? "null"
                : "byte[" + immagineDocumento.length + "]#" + Arrays.hashCode(immagineDocumento))
            + "]";
    }
}
