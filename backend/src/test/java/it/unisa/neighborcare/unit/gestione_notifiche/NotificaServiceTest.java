package it.unisa.neighborcare.unit.gestione_notifiche;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import it.unisa.neighborcare.model.dao.NotificaDAO;
import it.unisa.neighborcare.model.entity.Notifica;
import it.unisa.neighborcare.model.entity.TipoNotifica;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.EmailNotificationSender;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.EmailNotificationSenderConfigurabile;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.EsitoInvioNotifica;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.NotificaService;

@ExtendWith(MockitoExtension.class)
class NotificaServiceTest {
    @Mock
    private NotificaDAO notificaDAO;

    @Mock
    private EmailNotificationSender emailNotificationSender;

    @InjectMocks
    private NotificaService notificaService;

    @ParameterizedTest
    @EnumSource(TipoNotifica.class)
    void creaNotificaSupportaOgniTipoPrevisto(TipoNotifica tipoNotifica) {
        Notifica notifica = notifica(tipoNotifica, "codice-" + tipoNotifica);
        when(notificaDAO.inserisci(notifica)).thenReturn(1);

        assertEquals(EsitoInvioNotifica.CREATA, notificaService.creaNotifica(notifica));
        assertNotNull(notifica.getDataOra());
        verify(notificaDAO).inserisci(notifica);
    }

    @Test
    void rifiutaDatiObbligatoriAssentiPrimaDellaPersistenza() {
        assertThrows(IllegalArgumentException.class, () -> notificaService.creaNotifica(null));
        assertThrows(
            IllegalArgumentException.class,
            () -> notificaService.creaNotifica(
                notifica(TipoNotifica.MESSAGGIO_RICEVUTO, null, null, "Testo sintetico")
            )
        );
        verify(notificaDAO, never()).inserisci(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void generaCodiceQuandoNonFornito() {
        Notifica notifica = notifica(TipoNotifica.MESSAGGIO_RICEVUTO, null);
        when(notificaDAO.inserisci(notifica)).thenReturn(1);

        assertEquals(EsitoInvioNotifica.CREATA, notificaService.creaNotifica(notifica));
        assertNotNull(notifica.getCodiceNotifica());
        verify(notificaDAO).inserisci(notifica);
    }

    @Test
    void codiceDuplicatoNonReinserisceENonInviaDiNuovo() {
        Notifica notifica = notifica(TipoNotifica.DISATTIVAZIONE_CONFERMATA, "evento-duplicato");
        when(notificaDAO.inserisci(notifica)).thenThrow(new DuplicateKeyException("duplicate"));

        assertEquals(EsitoInvioNotifica.GIA_PRESENTE, notificaService.inviaNotifica(notifica));
        verify(emailNotificationSender, never()).invia(notifica);
    }

    @Test
    void emailDisabilitataVieneEsplicitamenteSegnalata() {
        EmailNotificationSenderConfigurabile senderDisabilitato =
            new EmailNotificationSenderConfigurabile(false);
        NotificaService servizioConEmailDisabilitata =
            new NotificaService(notificaDAO, senderDisabilitato);
        Notifica notifica = notifica(TipoNotifica.DISATTIVAZIONE_CONFERMATA, "email-disabilitata");
        when(notificaDAO.inserisci(notifica)).thenReturn(1);

        assertEquals(
            EsitoInvioNotifica.NON_CONFIGURATA,
            servizioConEmailDisabilitata.inviaNotifica(notifica)
        );
    }

    @Test
    void erroreEmailNonAnnullaLaPersistenza() {
        Notifica notifica = notifica(TipoNotifica.DISATTIVAZIONE_CONFERMATA, "email-fallita");
        when(notificaDAO.inserisci(notifica)).thenReturn(1);
        when(emailNotificationSender.invia(notifica)).thenThrow(new IllegalStateException("sender failure"));

        assertEquals(EsitoInvioNotifica.FALLITA, notificaService.inviaNotifica(notifica));
        verify(notificaDAO).inserisci(notifica);
    }

    @Test
    void erroreDiPersistenzaVienePropagato() {
        Notifica notifica = notifica(TipoNotifica.MESSAGGIO_RICEVUTO, "persistenza-fallita");
        when(notificaDAO.inserisci(notifica)).thenThrow(new IllegalStateException("database failure"));

        assertThrows(IllegalStateException.class, () -> notificaService.creaNotifica(notifica));
        verify(emailNotificationSender, never()).invia(notifica);
    }

    private static Notifica notifica(TipoNotifica tipoNotifica, String codiceNotifica) {
        return notifica(tipoNotifica, codiceNotifica, "Avviso", "Testo sintetico");
    }

    private static Notifica notifica(
        TipoNotifica tipoNotifica,
        String codiceNotifica,
        String titolo,
        String testo
    ) {
        Notifica notifica = new Notifica();
        notifica.setCodiceNotifica(codiceNotifica);
        notifica.setTitolo(titolo);
        notifica.setTesto(testo);
        notifica.setTipoNotifica(tipoNotifica);
        notifica.setIdDestinatario(101);
        return notifica;
    }
}
