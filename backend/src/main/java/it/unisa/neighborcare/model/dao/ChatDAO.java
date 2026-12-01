package it.unisa.neighborcare.model.dao;

import java.util.Optional;

import it.unisa.neighborcare.model.entity.Chat;

public interface ChatDAO {
    int crea(Chat chat);
    Optional<Chat> trovaPerRichiesta(Integer idRichiesta);
}
