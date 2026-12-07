package it.unisa.neighborcare.sottosistemi.gestione_neighbor.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.web.multipart.MultipartFile;

public record RegistrazioneNeighborDTO(
    String nome,
    String cognome,
    LocalDate dataNascita,
    String indirizzo,
    String email,
    String password,
    Integer idComunita,
    String tipoDocumento,
    String codiceDocumento,
    List<MultipartFile> immagineDocumento
) {
}
