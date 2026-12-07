package it.unisa.neighborcare.sottosistemi.gestione_neighbor.controller;

import java.io.IOException;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.neighborcare.sottosistemi.gestione_neighbor.service.NeighborService;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.controller.RegistrazioneBeneficiarioDTO;

@RestController
@RequestMapping("/api/auth")
public class RegistrazioneNeighborController {
    private final NeighborService neighborService;

    public RegistrazioneNeighborController(NeighborService neighborService) {
        this.neighborService = neighborService;
    }

    @PostMapping(path = "/registrazione", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> registrazione(@ModelAttribute RegistrazioneNeighborDTO dati) {
        List<org.springframework.web.multipart.MultipartFile> file = dati.immagineDocumento();
        if (file == null || file.size() != 1 || file.getFirst().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Caricare un solo documento PDF");
        }
        byte[] contenuto;
        try {
            contenuto = file.getFirst().getBytes();
        } catch (IOException errore) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Impossibile leggere il documento PDF", errore);
        }
        if (contenuto.length > 5 * 1024 * 1024) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Il documento PDF supera 5 MB");
        }

        neighborService.registra(
            new RegistrazioneBeneficiarioDTO(
                dati.nome(),
                dati.cognome(),
                dati.dataNascita(),
                dati.indirizzo(),
                dati.email(),
                dati.password(),
                dati.idComunita()
            ),
            dati.tipoDocumento(),
            dati.codiceDocumento(),
            contenuto
        );
        return ResponseEntity.noContent().build();
    }
}
