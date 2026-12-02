package it.unisa.neighborcare.unit.gestione_neighbor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import it.unisa.neighborcare.model.dao.NeighborDAO;
import it.unisa.neighborcare.model.entity.Neighbor;
import it.unisa.neighborcare.model.entity.Notifica;
import it.unisa.neighborcare.model.entity.StatoNeighbor;
import it.unisa.neighborcare.model.entity.TipoNotifica;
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
}
