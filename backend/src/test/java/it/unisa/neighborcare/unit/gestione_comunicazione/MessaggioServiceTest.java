package it.unisa.neighborcare.unit.gestione_comunicazione;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.neighborcare.model.dao.MessaggioDAO;
import it.unisa.neighborcare.model.entity.Chat;
import it.unisa.neighborcare.model.entity.Messaggio;
import it.unisa.neighborcare.model.entity.Notifica;
import it.unisa.neighborcare.model.entity.Richiesta;
import it.unisa.neighborcare.model.entity.StatoRichiesta;
import it.unisa.neighborcare.model.entity.TipoNotifica;
import it.unisa.neighborcare.sottosistemi.gestione_comunicazione.service.ChatAccesso;
import it.unisa.neighborcare.sottosistemi.gestione_comunicazione.service.ChatService;
import it.unisa.neighborcare.sottosistemi.gestione_comunicazione.service.MessaggioService;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.EsitoInvioNotifica;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.NotificaService;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.UtenteAutenticato;

@ExtendWith(MockitoExtension.class)
class MessaggioServiceTest {
    private static final int ID_RICHIESTA = 12;
    private static final int ID_BENEFICIARIO = 5;
    private static final int ID_NEIGHBOR = 7;

    @Mock
    private ChatService chatService;

    @Mock
    private MessaggioDAO messaggioDAO;

    @Mock
    private NotificaService notificaService;

    @Mock
    private Authentication authentication;

    private MessaggioService messaggioService;
    private ChatAccesso accesso;
    private Richiesta richiesta;

    @BeforeEach
    void configuraServizioEChat() {
        messaggioService = new MessaggioService(chatService, messaggioDAO, notificaService);
        richiesta = new Richiesta();
        richiesta.setIdRichiesta(ID_RICHIESTA);
        richiesta.setIdBeneficiario(ID_BENEFICIARIO);
        richiesta.setIdNeighbor(ID_NEIGHBOR);
        richiesta.setCodiceRichiesta("REQ-25122027-0150");
        richiesta.setStato(StatoRichiesta.ACCETTATA);
        Chat chat = new Chat();
        chat.setIdChat(4);
        chat.setIdRichiesta(ID_RICHIESTA);
        accesso = new ChatAccesso(chat, richiesta, false);
        lenient().when(chatService.ottieniChat(ID_RICHIESTA, authentication)).thenReturn(accesso);
        lenient().when(notificaService.creaNotifica(any(Notifica.class)))
            .thenReturn(EsitoInvioNotifica.CREATA);
    }

    @Test
    void inviaMessaggioPersistendoMittenteEAvvisandoIlNeighbor() {
        autentica(utente(ID_BENEFICIARIO, "BENEFICIARIO"));

        Messaggio inviato = messaggioService.inviaMessaggio(
            ID_RICHIESTA,
            "Messaggio sintetico",
            authentication
        );

        assertEquals("Messaggio sintetico", inviato.getTesto());
        assertEquals(4, inviato.getIdChat());
        assertEquals(ID_BENEFICIARIO, inviato.getIdMittente());
        assertNotNull(inviato.getDataOra());
        verify(messaggioDAO).inserisci(inviato);
        ArgumentCaptor<Notifica> notifica = ArgumentCaptor.forClass(Notifica.class);
        verify(notificaService).creaNotifica(notifica.capture());
        assertEquals(ID_NEIGHBOR, notifica.getValue().getIdDestinatario());
        assertEquals(TipoNotifica.MESSAGGIO_RICEVUTO, notifica.getValue().getTipoNotifica());
    }

    @Test
    void rfNb13NeighborAssegnatoInviaEAvvisaIlBeneficiario() {
        autentica(utente(ID_NEIGHBOR, "NEIGHBOR"));

        messaggioService.inviaMessaggio(ID_RICHIESTA, "Risposta sintetica", authentication);

        ArgumentCaptor<Notifica> notifica = ArgumentCaptor.forClass(Notifica.class);
        verify(notificaService).creaNotifica(notifica.capture());
        assertEquals(ID_BENEFICIARIO, notifica.getValue().getIdDestinatario());
    }

    @Test
    void creaMessaggioUsaLoStessoFlussoAutorizzatoDiInvio() {
        autentica(utente(ID_BENEFICIARIO, "BENEFICIARIO"));

        Messaggio creato = messaggioService.creaMessaggio(
            ID_RICHIESTA,
            "Testo condiviso",
            authentication
        );

        assertEquals("Testo condiviso", creato.getTesto());
        verify(messaggioDAO).inserisci(creato);
        verify(notificaService).creaNotifica(any(Notifica.class));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "     "})
    void rifiutaMessaggiNulliVuotiOSpaziPrimaDiAccedereAllaChat(String testo) {
        assertStatus(
            HttpStatus.BAD_REQUEST,
            () -> messaggioService.inviaMessaggio(ID_RICHIESTA, testo, authentication)
        );
        verify(chatService, never()).ottieniChat(any(), any());
        verify(messaggioDAO, never()).inserisci(any());
        verify(notificaService, never()).creaNotifica(any());
    }

    @Test
    void accettaIlLimiteMassimoDi255Caratteri() {
        autentica(utente(ID_BENEFICIARIO, "BENEFICIARIO"));

        Messaggio inviato = messaggioService.inviaMessaggio(
            ID_RICHIESTA,
            "x".repeat(255),
            authentication
        );

        assertEquals(255, inviato.getTesto().length());
        verify(messaggioDAO).inserisci(inviato);
    }

    @Test
    void rifiutaMessaggiOltre255CaratteriSenzaPersistenza() {
        assertStatus(
            HttpStatus.BAD_REQUEST,
            () -> messaggioService.inviaMessaggio(
                ID_RICHIESTA,
                "x".repeat(256),
                authentication
            )
        );
        verify(messaggioDAO, never()).inserisci(any());
    }

    @Test
    void bloccaInvioInSolaLettura() {
        accesso = new ChatAccesso(accesso.chat(), richiesta, true);
        when(chatService.ottieniChat(ID_RICHIESTA, authentication)).thenReturn(accesso);

        assertStatus(
            HttpStatus.CONFLICT,
            () -> messaggioService.inviaMessaggio(ID_RICHIESTA, "Testo", authentication)
        );
        verify(messaggioDAO, never()).inserisci(any());
        verify(notificaService, never()).creaNotifica(any());
    }

    @Test
    void richiedeUnUtenteAutenticatoConPrincipalDiDominio() {
        when(authentication.getPrincipal()).thenReturn("non autenticato");

        assertStatus(
            HttpStatus.UNAUTHORIZED,
            () -> messaggioService.inviaMessaggio(ID_RICHIESTA, "Testo", authentication)
        );
        verify(messaggioDAO, never()).inserisci(any());
    }

    @Test
    void rifiutaAutenticazioneAssenteEDEntitaChatNonValida() {
        when(chatService.ottieniChat(ID_RICHIESTA, null)).thenReturn(accesso);
        assertStatus(
            HttpStatus.UNAUTHORIZED,
            () -> messaggioService.inviaMessaggio(ID_RICHIESTA, "Testo", null)
        );

        Chat chatSenzaIdentificativo = new Chat();
        accesso = new ChatAccesso(chatSenzaIdentificativo, richiesta, false);
        when(chatService.ottieniChat(ID_RICHIESTA, authentication)).thenReturn(accesso);
        when(authentication.getPrincipal()).thenReturn(utente(ID_BENEFICIARIO, "BENEFICIARIO"));
        assertThrows(
            IllegalArgumentException.class,
            () -> messaggioService.inviaMessaggio(ID_RICHIESTA, "Testo", authentication)
        );
        verify(messaggioDAO, never()).inserisci(any());
        verify(notificaService, never()).creaNotifica(any());
    }

    @Test
    void segnalaFallimentoDellaNotificaDopoIlTentativoDiPersistenza() {
        autentica(utente(ID_BENEFICIARIO, "BENEFICIARIO"));
        when(notificaService.creaNotifica(any(Notifica.class)))
            .thenReturn(EsitoInvioNotifica.GIA_PRESENTE);

        assertThrows(
            IllegalStateException.class,
            () -> messaggioService.inviaMessaggio(ID_RICHIESTA, "Testo", authentication)
        );

        verify(messaggioDAO).inserisci(any(Messaggio.class));
    }

    private void autentica(UtenteAutenticato utente) {
        when(authentication.getPrincipal()).thenReturn(utente);
    }

    private static UtenteAutenticato utente(int id, String ruolo) {
        return new UtenteAutenticato(
            id,
            "Utente",
            "Sintetico",
            "utente@example.test",
            "hash-sintetico",
            ruolo,
            3,
            true
        );
    }

    private static void assertStatus(HttpStatus stato, Runnable operazione) {
        ResponseStatusException errore = assertThrows(ResponseStatusException.class, operazione::run);
        assertEquals(stato, errore.getStatusCode());
    }
}
