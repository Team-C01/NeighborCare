package it.unisa.neighborcare.unit.gestione_comunicazione;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.neighborcare.model.dao.ChatDAO;
import it.unisa.neighborcare.model.dao.MessaggioDAO;
import it.unisa.neighborcare.model.dao.RichiestaDAO;
import it.unisa.neighborcare.model.entity.Chat;
import it.unisa.neighborcare.model.entity.Messaggio;
import it.unisa.neighborcare.model.entity.Richiesta;
import it.unisa.neighborcare.model.entity.StatoRichiesta;
import it.unisa.neighborcare.sottosistemi.gestione_comunicazione.service.ChatAccesso;
import it.unisa.neighborcare.sottosistemi.gestione_comunicazione.service.ChatService;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.AutorizzazioneService;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {
    private static final int ID_RICHIESTA = 12;

    @Mock
    private ChatDAO chatDAO;

    @Mock
    private MessaggioDAO messaggioDAO;

    @Mock
    private RichiestaDAO richiestaDAO;

    @Mock
    private AutorizzazioneService autorizzazioneService;

    @Mock
    private Authentication authentication;

    private ChatService chatService;
    private Richiesta richiesta;

    @BeforeEach
    void configuraServizioERichiesta() {
        chatService = new ChatService(chatDAO, messaggioDAO, richiestaDAO, autorizzazioneService);
        richiesta = new Richiesta();
        richiesta.setIdRichiesta(ID_RICHIESTA);
        richiesta.setIdBeneficiario(5);
        richiesta.setIdNeighbor(7);
        richiesta.setStato(StatoRichiesta.ACCETTATA);
        lenient().when(richiestaDAO.trovaPerId(ID_RICHIESTA)).thenReturn(Optional.of(richiesta));
        lenient().when(autorizzazioneService.partecipanteRichiesta(ID_RICHIESTA, authentication))
            .thenReturn(true);
    }

    @ParameterizedTest
    @EnumSource(value = StatoRichiesta.class, names = {"ACCETTATA", "RITIRATA", "CONSEGNATA"})
    void tcB15_8CreaUnaChatNegliStatiOperativi(StatoRichiesta stato) {
        richiesta.setStato(stato);
        when(chatDAO.trovaPerRichiesta(ID_RICHIESTA)).thenReturn(Optional.empty());

        ChatAccesso accesso = chatService.ottieniChat(ID_RICHIESTA, authentication);

        assertEquals(ID_RICHIESTA, accesso.chat().getIdRichiesta());
        assertFalse(accesso.solaLettura());
        verify(chatDAO).crea(accesso.chat());
    }

    @Test
    void riutilizzaLaChatEsistenteDellaRichiesta() {
        Chat chat = chat();
        when(chatDAO.trovaPerRichiesta(ID_RICHIESTA)).thenReturn(Optional.of(chat));

        ChatAccesso accesso = chatService.ottieniChat(ID_RICHIESTA, authentication);

        assertEquals(chat, accesso.chat());
        assertFalse(accesso.solaLettura());
        verify(chatDAO, never()).crea(chat);
    }

    @Test
    void tcB15_5ConsenteLaConsultazioneSolaLetturaDellaChatEsistenteInStatoNonOperativo() {
        richiesta.setStato(StatoRichiesta.COMPLETATA);
        Chat chat = chat();
        when(chatDAO.trovaPerRichiesta(ID_RICHIESTA)).thenReturn(Optional.of(chat));

        ChatAccesso accesso = chatService.ottieniChat(ID_RICHIESTA, authentication);

        assertEquals(chat, accesso.chat());
        assertTrue(accesso.solaLettura());
        verify(chatDAO, never()).crea(chat);
    }

    @Test
    void nonCreaUnaChatMancanteInStatoSolaLettura() {
        richiesta.setStato(StatoRichiesta.IN_ATTESA);
        when(chatDAO.trovaPerRichiesta(ID_RICHIESTA)).thenReturn(Optional.empty());

        assertStatus(HttpStatus.CONFLICT, () -> chatService.ottieniChat(ID_RICHIESTA, authentication));
        verify(chatDAO, never()).crea(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void creaChatEsplicitamenteSoloNegliStatiOperativi() {
        Chat chat = chatService.creaChat(ID_RICHIESTA, authentication);

        assertEquals(ID_RICHIESTA, chat.getIdRichiesta());
        verify(chatDAO).crea(chat);

        richiesta.setStato(StatoRichiesta.COMPLETATA);
        assertStatus(HttpStatus.CONFLICT, () -> chatService.creaChat(ID_RICHIESTA, authentication));
    }

    @Test
    void tcB15_4RifiutaRichiestaSenzaNeighborAssegnato() {
        richiesta.setIdNeighbor(null);

        assertStatus(HttpStatus.CONFLICT, () -> chatService.ottieniChat(ID_RICHIESTA, authentication));
        verify(chatDAO, never()).crea(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void tcB15_2AndTcB15_3RifiutaUtentiNonPartecipantiEIdRichiestaNonValido() {
        when(autorizzazioneService.partecipanteRichiesta(ID_RICHIESTA, authentication))
            .thenReturn(false);
        assertStatus(HttpStatus.FORBIDDEN, () -> chatService.ottieniChat(ID_RICHIESTA, authentication));

        assertStatus(HttpStatus.BAD_REQUEST, () -> chatService.ottieniChat(null, authentication));
        assertStatus(HttpStatus.BAD_REQUEST, () -> chatService.ottieniChat(0, authentication));
        verify(chatDAO, never()).crea(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void restituisceNotFoundSeLaRichiestaNonEsiste() {
        when(richiestaDAO.trovaPerId(99)).thenReturn(Optional.empty());

        assertStatus(HttpStatus.NOT_FOUND, () -> chatService.ottieniChat(99, authentication));
    }

    @Test
    void restituisceMessaggiImmutabiliPerLaChatAutorizzata() {
        Chat chat = chat();
        List<Messaggio> messaggi = List.of(new Messaggio());
        when(chatDAO.trovaPerRichiesta(ID_RICHIESTA)).thenReturn(Optional.of(chat));
        when(messaggioDAO.trovaPerChat(chat.getIdChat())).thenReturn(messaggi);

        List<Messaggio> ottenuti = chatService.ottieniMessaggi(ID_RICHIESTA, authentication);

        assertEquals(messaggi, ottenuti);
        assertThrows(UnsupportedOperationException.class, () -> ottenuti.add(new Messaggio()));
    }

    @Test
    void rifiutaAccessoChatNonValidoPerLaLetturaMessaggi() {
        assertThrows(IllegalArgumentException.class, () -> chatService.ottieniMessaggi((ChatAccesso) null));
        assertThrows(
            IllegalArgumentException.class,
            () -> chatService.ottieniMessaggi(new ChatAccesso(null, richiesta, false))
        );
        Chat senzaId = new Chat();
        assertThrows(
            IllegalArgumentException.class,
            () -> chatService.ottieniMessaggi(new ChatAccesso(senzaId, richiesta, false))
        );
    }

    private static Chat chat() {
        Chat chat = new Chat();
        chat.setIdChat(4);
        chat.setIdRichiesta(ID_RICHIESTA);
        return chat;
    }

    private static void assertStatus(HttpStatus stato, Runnable operazione) {
        ResponseStatusException errore = assertThrows(ResponseStatusException.class, operazione::run);
        assertEquals(stato, errore.getStatusCode());
    }
}
