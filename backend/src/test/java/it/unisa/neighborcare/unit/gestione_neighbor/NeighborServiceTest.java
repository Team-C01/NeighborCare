package it.unisa.neighborcare.unit.gestione_neighbor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.neighborcare.model.dao.NeighborDAO;
import it.unisa.neighborcare.model.dao.RichiestaDAO;
import it.unisa.neighborcare.model.entity.Neighbor;
import it.unisa.neighborcare.model.entity.Notifica;
import it.unisa.neighborcare.model.entity.StatoNeighbor;
import it.unisa.neighborcare.model.entity.TipoNotifica;
import it.unisa.neighborcare.sottosistemi.gestione_neighbor.service.MotivoDisattivazione;
import it.unisa.neighborcare.sottosistemi.gestione_neighbor.service.NeighborService;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.EsitoInvioNotifica;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.NotificaService;

@ExtendWith(MockitoExtension.class)
class NeighborServiceTest {
    private static final String CODICE_NEIGHBOR = "NB0012";
    private static final Integer ID_COMUNITA = 3;
    private static final Integer ID_UTENTE = 12;

    @Mock
    private NeighborDAO neighborDAO;

    @Mock
    private RichiestaDAO richiestaDAO;

    @Mock
    private NotificaService notificaService;

    @InjectMocks
    private NeighborService neighborService;

    @Test
    void tcC02_1CodiceNullNonRegistraLaVerifica() {
        assertThrows(
            RuntimeException.class,
            () -> neighborService.attivaNeighbor(null, ID_COMUNITA)
        );

        verificaNessunaTransizioneONotifica();
    }

    @Test
    void tcC02_2NeighborInesistenteNonRegistraLaVerifica() {
        when(neighborDAO.trovaInAttesaPerCodiceEComunita(CODICE_NEIGHBOR, ID_COMUNITA))
            .thenReturn(Optional.empty());

        assertThrows(
            RuntimeException.class,
            () -> neighborService.attivaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA)
        );

        verificaNessunaTransizioneONotifica();
    }

    @Test
    void tcC02_2NeighborGiaVerificatoNonVieneVerificatoNuovamente() {
        Neighbor neighborGiaVerificato = neighborInAttesa();
        neighborGiaVerificato.setStatoNeighbor(StatoNeighbor.VERIFICATO);
        when(neighborDAO.trovaInAttesaPerCodiceEComunita(CODICE_NEIGHBOR, ID_COMUNITA))
            .thenReturn(Optional.of(neighborGiaVerificato));

        assertThrows(
            RuntimeException.class,
            () -> neighborService.attivaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA)
        );

        verificaNessunaTransizioneONotifica();
    }

    @Test
    void tcC02_3NeighborInAttesaVieneVerificatoENotificato() {
        when(neighborDAO.trovaInAttesaPerCodiceEComunita(CODICE_NEIGHBOR, ID_COMUNITA))
            .thenReturn(Optional.of(neighborInAttesa()));
        when(neighborDAO.aggiornaStatoInAttesa(
            CODICE_NEIGHBOR,
            ID_COMUNITA,
            StatoNeighbor.VERIFICATO
        )).thenReturn(true);
        when(notificaService.creaNotifica(any(Notifica.class)))
            .thenReturn(EsitoInvioNotifica.CREATA);

        neighborService.attivaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA);

        verify(neighborDAO).aggiornaStatoInAttesa(
            CODICE_NEIGHBOR,
            ID_COMUNITA,
            StatoNeighbor.VERIFICATO
        );
        ArgumentCaptor<Notifica> notifica = ArgumentCaptor.forClass(Notifica.class);
        verify(notificaService).creaNotifica(notifica.capture());
        assertEquals(TipoNotifica.VERIFICA_CONFERMATA, notifica.getValue().getTipoNotifica());
        assertEquals(ID_UTENTE, notifica.getValue().getIdDestinatario());
    }

    @Test
    void ottieneProfiloNeighborInAttesaDellaComunita() {
        Neighbor neighbor = neighborInAttesa();
        when(neighborDAO.trovaInAttesaPerCodiceEComunita(CODICE_NEIGHBOR, ID_COMUNITA))
            .thenReturn(Optional.of(neighbor));

        assertEquals(neighbor, neighborService.ottieniProfiloInAttesa(CODICE_NEIGHBOR, ID_COMUNITA));
    }

    @Test
    void profiloNeighborInesistenteNonVieneRestituito() {
        when(neighborDAO.trovaInAttesaPerCodiceEComunita(CODICE_NEIGHBOR, ID_COMUNITA))
            .thenReturn(Optional.empty());

        assertThrows(
            RuntimeException.class,
            () -> neighborService.ottieniProfiloInAttesa(CODICE_NEIGHBOR, ID_COMUNITA)
        );
    }

    @Test
    void rifiutoAggiornaStatoENotificaIlNeighbor() {
        when(neighborDAO.trovaInAttesaPerCodiceEComunita(CODICE_NEIGHBOR, ID_COMUNITA))
            .thenReturn(Optional.of(neighborInAttesa()));
        when(neighborDAO.aggiornaStatoInAttesa(
            CODICE_NEIGHBOR,
            ID_COMUNITA,
            StatoNeighbor.RIFIUTATO
        )).thenReturn(true);
        when(notificaService.creaNotifica(any(Notifica.class)))
            .thenReturn(EsitoInvioNotifica.CREATA);

        neighborService.rifiutaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA);

        verify(neighborDAO).aggiornaStatoInAttesa(
            CODICE_NEIGHBOR,
            ID_COMUNITA,
            StatoNeighbor.RIFIUTATO
        );
        ArgumentCaptor<Notifica> notifica = ArgumentCaptor.forClass(Notifica.class);
        verify(notificaService).creaNotifica(notifica.capture());
        assertEquals(TipoNotifica.NEIGHBOR_RIFIUTATO, notifica.getValue().getTipoNotifica());
        assertEquals(ID_UTENTE, notifica.getValue().getIdDestinatario());
    }

    @Test
    void transizioneCondizionaleDelRifiutoFallitaNonCreaNotifica() {
        when(neighborDAO.trovaInAttesaPerCodiceEComunita(CODICE_NEIGHBOR, ID_COMUNITA))
            .thenReturn(Optional.of(neighborInAttesa()));
        when(neighborDAO.aggiornaStatoInAttesa(
            CODICE_NEIGHBOR,
            ID_COMUNITA,
            StatoNeighbor.RIFIUTATO
        )).thenReturn(false);

        assertThrows(
            RuntimeException.class,
            () -> neighborService.rifiutaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA)
        );

        verify(notificaService, never()).creaNotifica(any(Notifica.class));
    }

    @Test
    void transizioneCondizionaleFallitaNonCreaNotifica() {
        when(neighborDAO.trovaInAttesaPerCodiceEComunita(CODICE_NEIGHBOR, ID_COMUNITA))
            .thenReturn(Optional.of(neighborInAttesa()));
        when(neighborDAO.aggiornaStatoInAttesa(
            CODICE_NEIGHBOR,
            ID_COMUNITA,
            StatoNeighbor.VERIFICATO
        )).thenReturn(false);

        assertThrows(
            RuntimeException.class,
            () -> neighborService.attivaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA)
        );

        verify(notificaService, never()).creaNotifica(any(Notifica.class));
    }

    @Test
    void erroreNelCaricamentoDelProfiloNonAvviaLaTransizione() {
        when(neighborDAO.trovaInAttesaPerCodiceEComunita(CODICE_NEIGHBOR, ID_COMUNITA))
            .thenThrow(new IllegalStateException("errore sintetico di caricamento"));

        assertThrows(
            IllegalStateException.class,
            () -> neighborService.attivaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA)
        );

        verificaNessunaTransizioneONotifica();
    }

    @Test
    void erroreNellAggiornamentoDelloStatoNonCreaNotifica() {
        when(neighborDAO.trovaInAttesaPerCodiceEComunita(CODICE_NEIGHBOR, ID_COMUNITA))
            .thenReturn(Optional.of(neighborInAttesa()));
        when(neighborDAO.aggiornaStatoInAttesa(
            CODICE_NEIGHBOR,
            ID_COMUNITA,
            StatoNeighbor.VERIFICATO
        )).thenThrow(new IllegalStateException("errore sintetico di aggiornamento"));

        assertThrows(
            IllegalStateException.class,
            () -> neighborService.attivaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA)
        );

        verify(notificaService, never()).creaNotifica(any(Notifica.class));
    }

    @Test
    void erroreDuranteLaCreazioneDellaNotificaVienePropagato() {
        when(neighborDAO.trovaInAttesaPerCodiceEComunita(CODICE_NEIGHBOR, ID_COMUNITA))
            .thenReturn(Optional.of(neighborInAttesa()));
        when(neighborDAO.aggiornaStatoInAttesa(
            CODICE_NEIGHBOR,
            ID_COMUNITA,
            StatoNeighbor.VERIFICATO
        )).thenReturn(true);
        when(notificaService.creaNotifica(any(Notifica.class)))
            .thenThrow(new IllegalStateException("errore sintetico di notifica"));

        assertThrows(
            IllegalStateException.class,
            () -> neighborService.attivaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA)
        );

        verify(neighborDAO).aggiornaStatoInAttesa(
            CODICE_NEIGHBOR,
            ID_COMUNITA,
            StatoNeighbor.VERIFICATO
        );
    }

    @Test
    void tcC09_1CodiceAssenteONonValorizzatoBloccaLaDisattivazione() {
        for (String codiceNeighbor : new String[] {null, "", " "}) {
            assertStatus(
                HttpStatus.BAD_REQUEST,
                () -> neighborService.disattivaNeighbor(
                    codiceNeighbor,
                    ID_COMUNITA,
                    MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
                    null
                )
            );
        }

        verificaNessunaDisattivazione();
    }

    @Test
    void restituisceSoloINeighborVerificatiDellaComunita() {
        Neighbor neighbor = neighborVerificato();
        when(neighborDAO.trovaVerificatiPerComunita(ID_COMUNITA))
            .thenReturn(List.of(neighbor));

        assertEquals(List.of(neighbor), neighborService.ottieniNeighborsVerificati(ID_COMUNITA));
    }

    @Test
    void tcC09_2ProfiloNonVerificatoNonEAccessibile() {
        when(neighborDAO.trovaVerificatoPerCodiceEComunita(CODICE_NEIGHBOR, ID_COMUNITA))
            .thenReturn(Optional.empty());

        assertStatus(
            HttpStatus.NOT_FOUND,
            () -> neighborService.ottieniProfiloVerificato(CODICE_NEIGHBOR, ID_COMUNITA)
        );
    }

    @Test
    void restituisceIlProfiloVerificatoDellaComunita() {
        Neighbor neighbor = neighborVerificato();
        when(neighborDAO.trovaVerificatoPerCodiceEComunita(CODICE_NEIGHBOR, ID_COMUNITA))
            .thenReturn(Optional.of(neighbor));

        assertEquals(neighbor, neighborService.ottieniProfiloVerificato(CODICE_NEIGHBOR, ID_COMUNITA));
    }

    @Test
    void tcC09_2NeighborGiaDisattivatoNonVieneDisattivatoDiNuovo() {
        Neighbor neighbor = neighborVerificato();
        neighbor.setStatoNeighbor(StatoNeighbor.DISATTIVATO);
        when(neighborDAO.trovaPerCodice(CODICE_NEIGHBOR)).thenReturn(Optional.of(neighbor));

        assertStatus(
            HttpStatus.NOT_FOUND,
            () -> neighborService.disattivaNeighbor(
                CODICE_NEIGHBOR,
                ID_COMUNITA,
                MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
                null
            )
        );

        verificaNessunaDisattivazione();
    }

    @Test
    void neighborInesistenteNonVieneDisattivato() {
        when(neighborDAO.trovaPerCodice(CODICE_NEIGHBOR)).thenReturn(Optional.empty());

        assertStatus(
            HttpStatus.NOT_FOUND,
            () -> neighborService.disattivaNeighbor(
                CODICE_NEIGHBOR,
                ID_COMUNITA,
                MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
                null
            )
        );

        verificaNessunaDisattivazione();
    }

    @Test
    void neighborNonPiuDisponibileSottoLockNonVieneDisattivato() {
        when(neighborDAO.trovaPerCodice(CODICE_NEIGHBOR))
            .thenReturn(Optional.of(neighborVerificato()));
        when(neighborDAO.trovaPerIdUtenteConLock(ID_UTENTE)).thenReturn(Optional.empty());

        assertStatus(
            HttpStatus.NOT_FOUND,
            () -> neighborService.disattivaNeighbor(
                CODICE_NEIGHBOR,
                ID_COMUNITA,
                MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
                null
            )
        );

        verificaNessunaDisattivazione();
    }

    @Test
    void neighborModificatoPrimaDelLockNonVieneDisattivato() {
        Neighbor selezionato = neighborVerificato();
        Neighbor neighborBloccato = neighborVerificato();
        neighborBloccato.setStatoNeighbor(StatoNeighbor.DISATTIVATO);
        when(neighborDAO.trovaPerCodice(CODICE_NEIGHBOR)).thenReturn(Optional.of(selezionato));
        when(neighborDAO.trovaPerIdUtenteConLock(ID_UTENTE))
            .thenReturn(Optional.of(neighborBloccato));

        assertStatus(
            HttpStatus.CONFLICT,
            () -> neighborService.disattivaNeighbor(
                CODICE_NEIGHBOR,
                ID_COMUNITA,
                MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
                null
            )
        );

        verificaNessunaDisattivazione();
    }

    @Test
    void comunitaDiversaRilevataSottoLockBloccaLaDisattivazione() {
        Neighbor selezionato = neighborVerificato();
        Neighbor neighborBloccato = neighborVerificato();
        neighborBloccato.setIdComunita(ID_COMUNITA + 1);
        when(neighborDAO.trovaPerCodice(CODICE_NEIGHBOR)).thenReturn(Optional.of(selezionato));
        when(neighborDAO.trovaPerIdUtenteConLock(ID_UTENTE))
            .thenReturn(Optional.of(neighborBloccato));

        assertStatus(
            HttpStatus.NOT_FOUND,
            () -> neighborService.disattivaNeighbor(
                CODICE_NEIGHBOR,
                ID_COMUNITA,
                MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
                null
            )
        );

        verificaNessunaDisattivazione();
    }

    @Test
    void bloccaLaDisattivazioneSeIlNeighborAppartieneAUnAltraComunita() {
        Neighbor neighbor = neighborVerificato();
        neighbor.setIdComunita(ID_COMUNITA + 1);
        when(neighborDAO.trovaPerCodice(CODICE_NEIGHBOR)).thenReturn(Optional.of(neighbor));

        assertStatus(
            HttpStatus.NOT_FOUND,
            () -> neighborService.disattivaNeighbor(
                CODICE_NEIGHBOR,
                ID_COMUNITA,
                MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
                null
            )
        );

        verificaNessunaDisattivazione();
    }

    @Test
    void tcC09_3RichiestaInCaricoBloccaLaDisattivazione() {
        preparaDisattivazione();
        when(richiestaDAO.haRichiesteInCarico(ID_UTENTE)).thenReturn(true);

        assertStatus(
            HttpStatus.CONFLICT,
            () -> neighborService.disattivaNeighbor(
                CODICE_NEIGHBOR,
                ID_COMUNITA,
                MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
                null
            )
        );

        verify(neighborDAO, never()).disattiva(CODICE_NEIGHBOR, "Dimissioni volontarie");
        verify(notificaService, never()).creaNotifica(any(Notifica.class));
    }

    @Test
    void tcC09_4MotivoAssenteVieneRifiutato() {
        assertStatus(
            HttpStatus.BAD_REQUEST,
            () -> neighborService.disattivaNeighbor(CODICE_NEIGHBOR, ID_COMUNITA, null, null)
        );

        verificaNessunaDisattivazione();
    }

    @Test
    void tcC09_5NoteOltre255CaratteriVengonoRifiutate() {
        String note = "n".repeat(256);

        assertStatus(
            HttpStatus.BAD_REQUEST,
            () -> neighborService.disattivaNeighbor(
                CODICE_NEIGHBOR,
                ID_COMUNITA,
                MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
                note
            )
        );

        verificaNessunaDisattivazione();
    }

    @Test
    void tcC09_6DisattivaConNoteAssentiENotificaDopoIlCommit() {
        preparaDisattivazione();
        when(notificaService.creaNotifica(any(Notifica.class)))
            .thenReturn(EsitoInvioNotifica.CREATA);
        when(neighborDAO.disattiva(CODICE_NEIGHBOR, "Dimissioni volontarie")).thenReturn(true);

        avviaSincronizzazioneTransazione();
        try {
            neighborService.disattivaNeighbor(
                CODICE_NEIGHBOR,
                ID_COMUNITA,
                MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
                null
            );

            verify(neighborDAO).disattiva(CODICE_NEIGHBOR, "Dimissioni volontarie");
            verify(notificaService).creaNotifica(any(Notifica.class));
            verify(notificaService, never()).inviaEmailDopoCommit(any(Notifica.class));

            eseguiCallbackDopoCommit();
            verify(notificaService).inviaEmailDopoCommit(any(Notifica.class));
        } finally {
            terminaSincronizzazioneTransazione();
        }
    }

    @Test
    void tcC09_7DisattivaConNoteEComunicazioneComposta() {
        String note = "Trasferimento in un'altra città";
        String motivoCompleto = "Dimissioni volontarie - " + note;
        preparaDisattivazione();
        when(notificaService.creaNotifica(any(Notifica.class)))
            .thenReturn(EsitoInvioNotifica.CREATA);
        when(neighborDAO.disattiva(CODICE_NEIGHBOR, motivoCompleto)).thenReturn(true);
        when(notificaService.inviaEmailDopoCommit(any(Notifica.class)))
            .thenReturn(EsitoInvioNotifica.NON_CONFIGURATA);

        eseguiDisattivazioneConCommit(note);

        verify(neighborDAO).disattiva(CODICE_NEIGHBOR, motivoCompleto);
        ArgumentCaptor<Notifica> notifica = ArgumentCaptor.forClass(Notifica.class);
        verify(notificaService).creaNotifica(notifica.capture());
        assertEquals(TipoNotifica.DISATTIVAZIONE_CONFERMATA, notifica.getValue().getTipoNotifica());
        assertTrue(notifica.getValue().getTesto().contains(motivoCompleto));
        verify(notificaService).inviaEmailDopoCommit(any(Notifica.class));
    }

    @Test
    void accettaNoteAlLimiteDi255Caratteri() {
        String note = "n".repeat(255);
        String motivoCompleto = "Dimissioni volontarie - " + note;
        preparaDisattivazione();
        when(notificaService.creaNotifica(any(Notifica.class)))
            .thenReturn(EsitoInvioNotifica.CREATA);
        when(neighborDAO.disattiva(CODICE_NEIGHBOR, motivoCompleto)).thenReturn(true);

        eseguiDisattivazioneConCommit(note);

        verify(neighborDAO).disattiva(CODICE_NEIGHBOR, motivoCompleto);
    }

    @Test
    void accettaNoteDiUnCarattere() {
        preparaDisattivazione();
        when(notificaService.creaNotifica(any(Notifica.class)))
            .thenReturn(EsitoInvioNotifica.CREATA);
        when(neighborDAO.disattiva(
            CODICE_NEIGHBOR,
            "Dimissioni volontarie - x"
        )).thenReturn(true);

        eseguiDisattivazioneConCommit("x");

        verify(neighborDAO).disattiva(CODICE_NEIGHBOR, "Dimissioni volontarie - x");
    }

    @Test
    void normalizzaNoteVuoteOSpaziComeAssenti() {
        for (String note : List.of("", "   ")) {
            preparaDisattivazione();
            when(notificaService.creaNotifica(any(Notifica.class)))
                .thenReturn(EsitoInvioNotifica.CREATA);
            when(neighborDAO.disattiva(CODICE_NEIGHBOR, "Dimissioni volontarie")).thenReturn(true);

            eseguiDisattivazioneConCommit(note);
        }

        verify(neighborDAO, org.mockito.Mockito.times(2))
            .disattiva(CODICE_NEIGHBOR, "Dimissioni volontarie");
    }

    @Test
    void aggiornamentoCondizionaleFallitoNonCreaNotifica() {
        preparaDisattivazione();
        when(neighborDAO.disattiva(CODICE_NEIGHBOR, "Dimissioni volontarie")).thenReturn(false);

        assertStatus(
            HttpStatus.CONFLICT,
            () -> neighborService.disattivaNeighbor(
                CODICE_NEIGHBOR,
                ID_COMUNITA,
                MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
                null
            )
        );

        verify(notificaService, never()).creaNotifica(any(Notifica.class));
    }

    @Test
    void esitoEmailNonConfigurataNonAnnullaLaDisattivazione() {
        preparaDisattivazione();
        when(notificaService.creaNotifica(any(Notifica.class)))
            .thenReturn(EsitoInvioNotifica.CREATA);
        when(neighborDAO.disattiva(CODICE_NEIGHBOR, "Dimissioni volontarie")).thenReturn(true);
        when(notificaService.inviaEmailDopoCommit(any(Notifica.class)))
            .thenReturn(EsitoInvioNotifica.NON_CONFIGURATA);

        eseguiDisattivazioneConCommit(null);

        verify(neighborDAO).disattiva(CODICE_NEIGHBOR, "Dimissioni volontarie");
        verify(notificaService).creaNotifica(any(Notifica.class));
        verify(notificaService).inviaEmailDopoCommit(any(Notifica.class));
    }

    @Test
    void esitoEmailFallitaNonAnnullaLaDisattivazione() {
        preparaDisattivazione();
        when(notificaService.creaNotifica(any(Notifica.class)))
            .thenReturn(EsitoInvioNotifica.CREATA);
        when(neighborDAO.disattiva(CODICE_NEIGHBOR, "Dimissioni volontarie")).thenReturn(true);
        when(notificaService.inviaEmailDopoCommit(any(Notifica.class)))
            .thenReturn(EsitoInvioNotifica.FALLITA);

        eseguiDisattivazioneConCommit(null);

        verify(neighborDAO).disattiva(CODICE_NEIGHBOR, "Dimissioni volontarie");
        verify(notificaService).creaNotifica(any(Notifica.class));
        verify(notificaService).inviaEmailDopoCommit(any(Notifica.class));
    }

    @Test
    void inviaEmailSubitoQuandoNonEsisteUnaSincronizzazioneDiCommit() {
        preparaDisattivazione();
        when(notificaService.creaNotifica(any(Notifica.class)))
            .thenReturn(EsitoInvioNotifica.CREATA);
        when(neighborDAO.disattiva(CODICE_NEIGHBOR, "Dimissioni volontarie")).thenReturn(true);
        when(notificaService.inviaEmailDopoCommit(any(Notifica.class)))
            .thenReturn(EsitoInvioNotifica.NON_CONFIGURATA);

        neighborService.disattivaNeighbor(
            CODICE_NEIGHBOR,
            ID_COMUNITA,
            MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
            null
        );

        verify(notificaService).inviaEmailDopoCommit(any(Notifica.class));
    }

    @Test
    void motivoDisattivazioneEsponeLaDescrizioneDiDominio() {
        assertEquals(
            "Dimissioni volontarie",
            MotivoDisattivazione.DIMISSIONI_VOLONTARIE.getDescrizione()
        );
    }

    private void preparaDisattivazione() {
        Neighbor neighbor = neighborVerificato();
        when(neighborDAO.trovaPerCodice(CODICE_NEIGHBOR)).thenReturn(Optional.of(neighbor));
        when(neighborDAO.trovaPerIdUtenteConLock(ID_UTENTE)).thenReturn(Optional.of(neighbor));
        when(richiestaDAO.haRichiesteInCarico(ID_UTENTE)).thenReturn(false);
    }

    private void eseguiDisattivazioneConCommit(String note) {
        avviaSincronizzazioneTransazione();
        try {
            neighborService.disattivaNeighbor(
                CODICE_NEIGHBOR,
                ID_COMUNITA,
                MotivoDisattivazione.DIMISSIONI_VOLONTARIE,
                note
            );
            eseguiCallbackDopoCommit();
        } finally {
            terminaSincronizzazioneTransazione();
        }
    }

    private static void avviaSincronizzazioneTransazione() {
        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
    }

    private static void eseguiCallbackDopoCommit() {
        for (TransactionSynchronization sincronizzazione
            : TransactionSynchronizationManager.getSynchronizations()) {
            sincronizzazione.afterCommit();
        }
    }

    private static void terminaSincronizzazioneTransazione() {
        TransactionSynchronizationManager.clearSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(false);
    }

    private void verificaNessunaDisattivazione() {
        verify(neighborDAO, never()).disattiva(any(), any());
        verify(notificaService, never()).creaNotifica(any(Notifica.class));
    }

    private static void assertStatus(HttpStatus status, Runnable operazione) {
        ResponseStatusException errore = assertThrows(ResponseStatusException.class, operazione::run);
        assertEquals(status, errore.getStatusCode());
    }

    private void verificaNessunaTransizioneONotifica() {
        verify(neighborDAO, never()).aggiornaStatoInAttesa(
            any(),
            any(),
            any()
        );
        verify(notificaService, never()).creaNotifica(any(Notifica.class));
    }

    private static Neighbor neighborInAttesa() {
        Neighbor neighbor = new Neighbor();
        neighbor.setCodiceNeighbor(CODICE_NEIGHBOR);
        neighbor.setIdUtente(ID_UTENTE);
        neighbor.setIdComunita(ID_COMUNITA);
        neighbor.setStatoNeighbor(StatoNeighbor.IN_ATTESA_DI_VERIFICA);
        return neighbor;
    }

    private static Neighbor neighborVerificato() {
        Neighbor neighbor = new Neighbor();
        neighbor.setCodiceNeighbor(CODICE_NEIGHBOR);
        neighbor.setIdUtente(ID_UTENTE);
        neighbor.setIdComunita(ID_COMUNITA);
        neighbor.setStatoNeighbor(StatoNeighbor.VERIFICATO);
        return neighbor;
    }
}
