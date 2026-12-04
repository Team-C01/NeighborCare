package it.unisa.neighborcare.unit.gestione_utenti;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

import it.unisa.neighborcare.model.entity.Chat;
import it.unisa.neighborcare.model.entity.Messaggio;
import it.unisa.neighborcare.model.entity.Neighbor;
import it.unisa.neighborcare.model.entity.Richiesta;
import it.unisa.neighborcare.sottosistemi.gestione_comunita.service.ComunitaService;
import it.unisa.neighborcare.sottosistemi.gestione_comunicazione.service.ChatAccesso;
import it.unisa.neighborcare.sottosistemi.gestione_comunicazione.service.ChatService;
import it.unisa.neighborcare.sottosistemi.gestione_comunicazione.service.MessaggioService;
import it.unisa.neighborcare.sottosistemi.gestione_neighbor.service.MotivoDisattivazione;
import it.unisa.neighborcare.sottosistemi.gestione_neighbor.service.NeighborService;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.ApplicationFacade;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.LoginService;

@ExtendWith(MockitoExtension.class)
class ApplicationFacadeTest {
    private static final String CODICE_NEIGHBOR = "NB0012";
    private static final Integer ID_COMUNITA = 3;

    @Mock
    private LoginService loginService;

    @Mock
    private NeighborService neighborService;

    @Mock
    private ComunitaService comunitaService;

    @Mock
    private ChatService chatService;

    @Mock
    private MessaggioService messaggioService;

    @Mock
    private Authentication authentication;

    private ApplicationFacade applicationFacade;

    @BeforeEach
    void setUp() {
        applicationFacade = new ApplicationFacade(
            loginService,
            neighborService,
            comunitaService,
            chatService,
            messaggioService
        );
    }

    @Test
    void inoltraElencoEProfiloAlServizioCorretto() {
        List<Neighbor> neighbors = List.of(new Neighbor());
        Neighbor profilo = new Neighbor();
        when(comunitaService.ottieniNeighborsInAttesa(ID_COMUNITA)).thenReturn(neighbors);
        when(neighborService.ottieniProfiloInAttesa(CODICE_NEIGHBOR, ID_COMUNITA))
            .thenReturn(profilo);

        assertSame(neighbors, applicationFacade.ottieniNeighborsInAttesa(ID_COMUNITA));
        assertSame(
            profilo,
            applicationFacade.ottieniProfiloNeighborInAttesa(CODICE_NEIGHBOR, ID_COMUNITA)
        );

        verify(comunitaService).ottieniNeighborsInAttesa(ID_COMUNITA);
        verify(neighborService).ottieniProfiloInAttesa(CODICE_NEIGHBOR, ID_COMUNITA);
    }

    @Test
    void inoltraElencoEProfiloVerificatoAiServiziCondivisi() {
        List<Neighbor> neighbors = List.of(new Neighbor());
        Neighbor profilo = new Neighbor();
        when(neighborService.ottieniNeighborsVerificati(ID_COMUNITA)).thenReturn(neighbors);
        when(neighborService.ottieniProfiloVerificato(CODICE_NEIGHBOR, ID_COMUNITA))
            .thenReturn(profilo);

        assertSame(neighbors, applicationFacade.ottieniNeighborsVerificati(ID_COMUNITA));
        assertSame(
            profilo,
            applicationFacade.ottieniProfiloNeighborVerificato(CODICE_NEIGHBOR, ID_COMUNITA)
        );

        verify(neighborService).ottieniNeighborsVerificati(ID_COMUNITA);
        verify(neighborService).ottieniProfiloVerificato(CODICE_NEIGHBOR, ID_COMUNITA);
    }

    @Test
    void inoltraLaDisattivazioneAlServizioNeighbor() {
        applicationFacade.disattivaNeighbor(
            CODICE_NEIGHBOR,
            ID_COMUNITA,
            MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
            "Note sintetiche"
        );

        verify(neighborService).disattivaNeighbor(
            CODICE_NEIGHBOR,
            ID_COMUNITA,
            MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
            "Note sintetiche"
        );
    }

    @Test
    void inoltraVerificaERifiutoAlServizioNeighbor() {
        applicationFacade.attivaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA);
        applicationFacade.rifiutaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA);

        verify(neighborService).attivaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA);
        verify(neighborService).rifiutaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA);
    }

    @Test
    void inoltraOperazioniChatEMessaggiAiServiziDelSottosistema() {
        Chat chat = new Chat();
        Richiesta richiesta = new Richiesta();
        ChatAccesso accesso = new ChatAccesso(chat, richiesta, false);
        Messaggio messaggio = new Messaggio();
        List<Messaggio> messaggi = List.of(messaggio);
        when(chatService.ottieniChat(12, authentication)).thenReturn(accesso);
        when(chatService.ottieniMessaggi(accesso)).thenReturn(messaggi);
        when(chatService.ottieniMessaggi(12, authentication)).thenReturn(messaggi);
        when(messaggioService.inviaMessaggio(12, "Testo sintetico", authentication))
            .thenReturn(messaggio);
        when(messaggioService.creaMessaggio(12, "Testo sintetico", authentication))
            .thenReturn(messaggio);

        assertSame(accesso, applicationFacade.ottieniChat(12, authentication));
        applicationFacade.creaChat(12, authentication);
        assertSame(messaggi, applicationFacade.ottieniMessaggi(accesso));
        assertSame(messaggi, applicationFacade.ottieniMessaggi(12, authentication));
        assertSame(messaggio, applicationFacade.inviaMessaggio(12, "Testo sintetico", authentication));
        assertSame(messaggio, applicationFacade.creaMessaggio(12, "Testo sintetico", authentication));

        verify(chatService).ottieniChat(12, authentication);
        verify(chatService).creaChat(12, authentication);
        verify(chatService).ottieniMessaggi(accesso);
        verify(chatService).ottieniMessaggi(12, authentication);
        verify(messaggioService).inviaMessaggio(12, "Testo sintetico", authentication);
        verify(messaggioService).creaMessaggio(12, "Testo sintetico", authentication);
    }
}
