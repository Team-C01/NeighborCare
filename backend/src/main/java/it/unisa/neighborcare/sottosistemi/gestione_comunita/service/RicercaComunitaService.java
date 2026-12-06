package it.unisa.neighborcare.sottosistemi.gestione_comunita.service;

import java.util.Arrays;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.neighborcare.model.dao.ComunitaDAO;
import it.unisa.neighborcare.model.entity.ComunitaConCoordinatore;

@Service
public class RicercaComunitaService {
    private final ComunitaDAO comunitaDAO;

    public RicercaComunitaService(ComunitaDAO comunitaDAO) {
        this.comunitaDAO = comunitaDAO;
    }

    @Transactional(readOnly = true)
    public List<ComunitaConCoordinatore> cerca(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        if (query.length() > 100) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La ricerca della comunità non può superare 100 caratteri"
            );
        }
        List<String> parole = Arrays.stream(query.trim().split("\\s+"))
            .filter(parola -> !parola.isBlank())
            .toList();
        return List.copyOf(comunitaDAO.cercaPerParole(parole));
    }
}
