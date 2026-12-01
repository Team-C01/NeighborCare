package it.unisa.neighborcare.model.dao;

import java.util.List;

import it.unisa.neighborcare.model.entity.Messaggio;

public interface MessaggioDAO {
    int inserisci(Messaggio messaggio);
    List<Messaggio> trovaPerChat(Integer idChat);
}
