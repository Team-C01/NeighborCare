package it.unisa.neighborcare.sottosistemi.gestione_comunita.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import it.unisa.neighborcare.sottosistemi.gestione_comunita.service.RicercaComunitaService;

@RestController
@RequestMapping("/api/comunita")
public class ComunitaController {
    private final RicercaComunitaService ricercaComunitaService;

    public ComunitaController(RicercaComunitaService ricercaComunitaService) {
        this.ricercaComunitaService = ricercaComunitaService;
    }

    @GetMapping("/ricerca")
    public List<ComunitaRicercaDTO> cerca(@RequestParam(defaultValue = "") String q) {
        return ricercaComunitaService.cerca(q).stream()
            .map(ComunitaRicercaDTO::daEntita)
            .toList();
    }
}
