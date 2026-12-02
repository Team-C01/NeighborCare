package it.unisa.neighborcare.sottosistemi.gestione_comunita.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.neighborcare.model.dao.NeighborDAO;
import it.unisa.neighborcare.model.entity.Neighbor;

@Service
public class ComunitaService {
    private final NeighborDAO neighborDAO;

    public ComunitaService(NeighborDAO neighborDAO) {
        this.neighborDAO = neighborDAO;
    }

    @Transactional(readOnly = true)
    public List<Neighbor> ottieniNeighborsInAttesa(Integer idComunita) {
        if (idComunita == null || idComunita <= 0) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return List.copyOf(neighborDAO.trovaInAttesaPerComunita(idComunita));
    }
}
