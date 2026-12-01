package it.unisa.neighborcare.model.dao;

import java.util.List;

import it.unisa.neighborcare.model.entity.Notifica;

public interface NotificaDAO {
    int inserisci(Notifica notifica);
    List<Notifica> trovaPerDestinatario(Integer idDestinatario);
}
