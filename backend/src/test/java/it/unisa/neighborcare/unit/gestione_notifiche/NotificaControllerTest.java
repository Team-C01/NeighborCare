package it.unisa.neighborcare.unit.gestione_notifiche;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.neighborcare.model.entity.Notifica;
import it.unisa.neighborcare.model.entity.TipoNotifica;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.controller.NotificaController;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.controller.NotificaDTO;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.NotificaService;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.UtenteAutenticato;

@ExtendWith(MockitoExtension.class)
class NotificaControllerTest {
    @Mock
    private NotificaService notificaService;

    @InjectMocks
    private NotificaController notificaController;

    @Test
    void consultaSoloPerIdDellUtenteAutenticato() {
        UtenteAutenticato utente = new UtenteAutenticato(
            42, "Nome", "Cognome", "utente@example.test", "hash-sintetico",
            "BENEFICIARIO", null, true
        );
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
            utente,
            null,
            List.of(new SimpleGrantedAuthority("ROLE_BENEFICIARIO"))
        );
        Notifica notifica = new Notifica();
        notifica.setIdNotifica(8);
        notifica.setTitolo("Richiesta aggiornata");
        notifica.setTesto("La richiesta è stata accettata");
        notifica.setTipoNotifica(TipoNotifica.RICHIESTA_ACCETTATA);
        when(notificaService.trovaPerDestinatario(42)).thenReturn(List.of(notifica));

        List<NotificaDTO> notifiche = notificaController.notificheUtenteCorrente(authentication);

        assertEquals(1, notifiche.size());
        assertEquals("Richiesta aggiornata", notifiche.get(0).titolo());
        assertEquals(TipoNotifica.RICHIESTA_ACCETTATA, notifiche.get(0).tipoNotifica());
        verify(notificaService).trovaPerDestinatario(42);
    }

    @Test
    void rifiutaRichiestaSenzaUtenteAutenticatoValido() {
        assertThrows(
            ResponseStatusException.class,
            () -> notificaController.notificheUtenteCorrente(null)
        );
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
            "principal-non-valido",
            null,
            List.of(new SimpleGrantedAuthority("ROLE_BENEFICIARIO"))
        );
        assertThrows(
            ResponseStatusException.class,
            () -> notificaController.notificheUtenteCorrente(authentication)
        );
    }
}
