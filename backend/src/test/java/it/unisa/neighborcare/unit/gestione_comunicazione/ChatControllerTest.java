package it.unisa.neighborcare.unit.gestione_comunicazione;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.neighborcare.model.entity.Chat;
import it.unisa.neighborcare.model.entity.Messaggio;
import it.unisa.neighborcare.model.entity.Richiesta;
import it.unisa.neighborcare.sottosistemi.gestione_comunicazione.controller.ChatController;
import it.unisa.neighborcare.sottosistemi.gestione_comunicazione.controller.ChatDTO;
import it.unisa.neighborcare.sottosistemi.gestione_comunicazione.controller.InviaMessaggioDTO;
import it.unisa.neighborcare.sottosistemi.gestione_comunicazione.controller.MessaggioDTO;
import it.unisa.neighborcare.sottosistemi.gestione_comunicazione.service.ChatAccesso;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.ApplicationFacade;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.UtenteAutenticato;

@ExtendWith(MockitoExtension.class)
class ChatControllerTest {
    private static final int ID_RICHIESTA = 12;

    @Mock
    private ApplicationFacade applicationFacade;

    @Mock
    private Authentication authentication;

    private ChatController chatController;
    private ChatAccesso accesso;
    private Messaggio messaggio;

    @BeforeEach
    void configuraControllerEIdentita() {
        chatController = new ChatController(applicationFacade);
        Chat chat = new Chat();
        chat.setIdChat(4);
        chat.setIdRichiesta(ID_RICHIESTA);
        Richiesta richiesta = new Richiesta();
        richiesta.setIdRichiesta(ID_RICHIESTA);
        accesso = new ChatAccesso(chat, richiesta, false);

        messaggio = new Messaggio();
        messaggio.setIdMessaggio(9);
        messaggio.setTesto("Testo sintetico");
        messaggio.setDataOra(LocalDateTime.of(2026, 12, 4, 17, 0));
        messaggio.setIdMittente(5);

        UtenteAutenticato utente = new UtenteAutenticato(
            5, "Beneficiario", "Sintetico", "utente@example.test", "hash", "BENEFICIARIO", 3, true
        );
        lenient().when(authentication.isAuthenticated()).thenReturn(true);
        lenient().when(authentication.getPrincipal()).thenReturn(utente);
    }

    @Test
    void ottieniChatRestituisceMessaggiConIndicatoreDiMittenteCorrente() {
        when(applicationFacade.ottieniChat(ID_RICHIESTA, authentication)).thenReturn(accesso);
        when(applicationFacade.ottieniMessaggi(accesso)).thenReturn(List.of(messaggio));

        ChatDTO risultato = chatController.ottieniChat(ID_RICHIESTA, authentication);

        assertEquals(4, risultato.idChat());
        assertEquals(ID_RICHIESTA, risultato.idRichiesta());
        assertEquals(List.of(new MessaggioDTO(9, "Testo sintetico", messaggio.getDataOra(), true)),
            risultato.messaggi());
    }

    @Test
    void creaChatErestituisceLaConversazioneAggiornata() {
        when(applicationFacade.ottieniChat(ID_RICHIESTA, authentication)).thenReturn(accesso);
        when(applicationFacade.ottieniMessaggi(accesso)).thenReturn(List.of());

        ChatDTO risultato = chatController.creaChat(ID_RICHIESTA, authentication);

        verify(applicationFacade).creaChat(ID_RICHIESTA, authentication);
        assertEquals(4, risultato.idChat());
        assertEquals(List.of(), risultato.messaggi());
    }

    @Test
    void ottieniMessaggiMappaLaCronologia() {
        when(applicationFacade.ottieniMessaggi(ID_RICHIESTA, authentication))
            .thenReturn(List.of(messaggio));

        List<MessaggioDTO> risultato = chatController.ottieniMessaggi(ID_RICHIESTA, authentication);

        assertEquals(1, risultato.size());
        assertEquals("Testo sintetico", risultato.getFirst().testo());
        assertTrue(risultato.get(0).mio());
    }

    @Test
    void inviaMessaggioDelegaIlTestoERestituisceIlMittenteCorrente() {
        when(applicationFacade.inviaMessaggio(ID_RICHIESTA, "Testo sintetico", authentication))
            .thenReturn(messaggio);

        MessaggioDTO risultato = chatController.inviaMessaggio(
            ID_RICHIESTA,
            new InviaMessaggioDTO("Testo sintetico"),
            authentication
        );

        assertEquals("Testo sintetico", risultato.testo());
        assertTrue(risultato.mio());
        verify(applicationFacade).inviaMessaggio(ID_RICHIESTA, "Testo sintetico", authentication);
    }

    @Test
    void rifiutaBodyMessaggioAssente() {
        ResponseStatusException errore = assertThrows(
            ResponseStatusException.class,
            () -> chatController.inviaMessaggio(ID_RICHIESTA, null, authentication)
        );

        assertEquals(HttpStatus.BAD_REQUEST, errore.getStatusCode());
    }

    @Test
    void richiedeUnUtenteAutenticatoPerEsportareDtoConIdentitaMittente() {
        when(authentication.isAuthenticated()).thenReturn(false);
        when(applicationFacade.ottieniChat(ID_RICHIESTA, authentication)).thenReturn(accesso);
        when(applicationFacade.ottieniMessaggi(accesso)).thenReturn(List.of(messaggio));

        ResponseStatusException errore = assertThrows(
            ResponseStatusException.class,
            () -> chatController.ottieniChat(ID_RICHIESTA, authentication)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, errore.getStatusCode());
    }

    @Test
    void tcB15_1RifiutaIdentitaBeneficiarioNonDisponibile() {
        when(applicationFacade.ottieniChat(ID_RICHIESTA, null)).thenReturn(accesso);
        when(applicationFacade.ottieniMessaggi(accesso)).thenReturn(List.of(messaggio));

        ResponseStatusException errore = assertThrows(
            ResponseStatusException.class,
            () -> chatController.ottieniChat(ID_RICHIESTA, null)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, errore.getStatusCode());
    }

    @Test
    void rifiutaPrincipalNonDiDominio() {
        when(authentication.getPrincipal()).thenReturn("principal esterno");
        when(applicationFacade.ottieniChat(ID_RICHIESTA, authentication)).thenReturn(accesso);
        when(applicationFacade.ottieniMessaggi(accesso)).thenReturn(List.of(messaggio));

        ResponseStatusException errore = assertThrows(
            ResponseStatusException.class,
            () -> chatController.ottieniChat(ID_RICHIESTA, authentication)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, errore.getStatusCode());
    }
}
