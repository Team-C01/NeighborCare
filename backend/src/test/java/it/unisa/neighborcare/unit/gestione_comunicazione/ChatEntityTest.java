package it.unisa.neighborcare.unit.gestione_comunicazione;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import it.unisa.neighborcare.model.entity.Chat;
import it.unisa.neighborcare.model.entity.Messaggio;

class ChatEntityTest {
    @Test
    void aggiungiMessaggioAssociaLaChatSoloConContenutoValido() {
        Chat chat = new Chat();
        chat.setIdChat(4);
        Messaggio messaggio = new Messaggio();
        messaggio.setTesto("Messaggio sintetico");

        assertTrue(chat.aggiungiMessaggio(messaggio));
        assertEquals(4, messaggio.getIdChat());
    }

    @Test
    void aggiungiMessaggioRifiutaChatMessaggiEContenutiNonValidi() {
        Chat chat = new Chat();
        Messaggio valido = new Messaggio();
        valido.setTesto("Messaggio sintetico");
        assertFalse(chat.aggiungiMessaggio(valido));

        chat.setIdChat(4);
        assertFalse(chat.aggiungiMessaggio(null));

        Messaggio vuoto = new Messaggio();
        assertFalse(chat.aggiungiMessaggio(vuoto));
        vuoto.setTesto("   ");
        assertFalse(chat.aggiungiMessaggio(vuoto));
        vuoto.setTesto("x".repeat(256));
        assertFalse(chat.aggiungiMessaggio(vuoto));
    }
}
