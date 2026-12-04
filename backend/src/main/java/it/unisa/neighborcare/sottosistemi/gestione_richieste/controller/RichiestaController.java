package it.unisa.neighborcare.sottosistemi.gestione_richieste.controller;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.neighborcare.model.entity.Richiesta;
import it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.dto.DatiRichiestaDTO;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.service.LimiteRichiesteRaggiuntoException;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.service.RichiestaService;

@RestController
@RequestMapping("/api/richieste")
public class RichiestaController {
    private static final Set<String> FORMATI_AUDIO = Set.of(
        "audio/webm",
        "audio/ogg",
        "audio/wav",
        "audio/mp4",
        "audio/mpeg"
    );
    private final RichiestaService richiestaService;

    public RichiestaController(RichiestaService richiestaService) {
        this.richiestaService = richiestaService;
    }

    @PostMapping
    public ResponseEntity<RisultatoCreazioneRichiestaDTO> crea(
        @RequestBody DatiRichiestaDTO dati,
        Authentication authentication
    ) {
        Richiesta richiesta = richiestaService.creaRichiesta(dati, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(
            new RisultatoCreazioneRichiestaDTO(
                richiesta.getCodiceRichiesta(),
                richiesta.getStato().name(),
                "Richiesta " + richiesta.getCodiceRichiesta() + " creata con successo"
            )
        );
    }

    @PostMapping(path = "/ia", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DatiRichiestaDTO anteprimaConIA(
        @RequestParam("audio") MultipartFile audio,
        @RequestParam("durataSecondi") Integer durataSecondi,
        Authentication authentication
    ) {
        if (audio == null || audio.isEmpty()) {
            throw new IllegalArgumentException("Registrazione audio vuota");
        }
        if (durataSecondi == null || durataSecondi < 1 || durataSecondi > 120) {
            throw new IllegalArgumentException("La registrazione deve durare da 1 a 120 secondi");
        }
        String tipoAudio = audio.getContentType();
        if (tipoAudio == null
            || !FORMATI_AUDIO.contains(tipoAudio.split(";", 2)[0].trim().toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Formato audio non supportato");
        }
        try {
            return richiestaService.anteprimaRichiestaConIA(audio.getBytes(), authentication);
        } catch (IOException errore) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Impossibile leggere la registrazione audio");
        }
    }

    @GetMapping("/mie")
    public List<RichiestaDTO> mie(Authentication authentication) {
        return richiestaService.ottieniRichiesteBeneficiario(authentication).stream()
            .map(RichiestaDTO::daEntita)
            .toList();
    }

    @GetMapping("/assegnate")
    public List<RichiestaChatDTO> assegnate(Authentication authentication) {
        return richiestaService.ottieniRichiesteAssegnate(authentication).stream()
            .map(RichiestaChatDTO::daEntita)
            .toList();
    }

    @GetMapping("/comunita")
    public List<RichiestaDisponibileDTO> dellaComunita(Authentication authentication) {
        return richiestaService.ottieniRichiesteInAttesaDellaComunita(authentication).stream()
            .map(RichiestaDisponibileDTO::daEntita)
            .toList();
    }

    @GetMapping("/{idRichiesta}/dettagli")
    public RichiestaDettaglioParzialeDTO dettagliParziali(
        @PathVariable Integer idRichiesta,
        Authentication authentication
    ) {
        return richiestaService.ottieniDettagliParziali(idRichiesta, authentication);
    }

    @GetMapping("/{idRichiesta}/dettagli-completi")
    public RichiestaDettaglioCompletoDTO dettagliCompleti(
        @PathVariable Integer idRichiesta,
        Authentication authentication
    ) {
        return richiestaService.ottieniDettagliCompleti(idRichiesta, authentication);
    }

    @PostMapping("/{idRichiesta}/accetta")
    public RichiestaDettaglioCompletoDTO accetta(
        @PathVariable Integer idRichiesta,
        Authentication authentication
    ) {
        return richiestaService.accettaRichiesta(idRichiesta, authentication);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErroreRichiestaDTO> datiNonValidi(IllegalArgumentException errore) {
        return ResponseEntity.badRequest().body(new ErroreRichiestaDTO(errore.getMessage()));
    }

    @ExceptionHandler(LimiteRichiesteRaggiuntoException.class)
    public ResponseEntity<ErroreRichiestaDTO> limiteRichiesteRaggiunto(
        LimiteRichiesteRaggiuntoException errore
    ) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(new ErroreRichiestaDTO(errore.getMessage()));
    }

    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<Void> nonAutorizzato() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }
}
