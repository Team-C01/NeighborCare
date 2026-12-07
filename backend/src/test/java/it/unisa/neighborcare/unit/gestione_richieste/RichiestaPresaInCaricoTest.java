package it.unisa.neighborcare.unit.gestione_richieste;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.neighborcare.model.dao.BeneficiarioDAO;
import it.unisa.neighborcare.model.dao.NeighborDAO;
import it.unisa.neighborcare.model.dao.RichiestaDAO;
import it.unisa.neighborcare.model.entity.Beneficiario;
import it.unisa.neighborcare.model.entity.Neighbor;
import it.unisa.neighborcare.model.entity.Notifica;
import it.unisa.neighborcare.model.entity.Richiesta;
import it.unisa.neighborcare.model.entity.StatoNeighbor;
import it.unisa.neighborcare.model.entity.StatoRichiesta;
import it.unisa.neighborcare.model.entity.TipoNotifica;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.EsitoInvioNotifica;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.NotificaService;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.controller.RichiestaDettaglioCompletoDTO;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.controller.RichiestaDettaglioParzialeDTO;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.service.RichiestaService;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.UtenteAutenticato;

@ExtendWith(MockitoExtension.class)
class RichiestaPresaInCaricoTest {
    private static final int ID_NEIGHBOR = 42;
    private static final int ID_BENEFICIARIO = 84;
    private static final int ID_COMUNITA = 7;
    private static final int ID_RICHIESTA = 12;

    @Mock
    private RichiestaDAO richiestaDAO;

    @Mock
    private BeneficiarioDAO beneficiarioDAO;

    @Mock
    private NeighborDAO neighborDAO;

    @Mock
    private NotificaService notificaService;

    private RichiestaService richiestaService;
    private Authentication autenticazioneNeighbor;
    private Neighbor neighbor;
    private Richiesta richiesta;
    private Beneficiario beneficiario;

    @BeforeEach
    void configuraFixtureSintetiche() {
        richiestaService = new RichiestaService(
                richiestaDAO,
                beneficiarioDAO,
                neighborDAO,
                notificaService
        );

        autenticazioneNeighbor = autenticazioneNeighbor(ID_NEIGHBOR);

        neighbor = new Neighbor();
        neighbor.setIdUtente(ID_NEIGHBOR);
        neighbor.setIdComunita(ID_COMUNITA);
        neighbor.setStatoNeighbor(StatoNeighbor.VERIFICATO);
        neighbor.setNome("NomeNeighbor");
        neighbor.setCognome("Sintetico");

        lenient().when(neighborDAO.trovaPerIdUtente(ID_NEIGHBOR))
                .thenReturn(Optional.of(neighbor));
        lenient().when(neighborDAO.trovaPerIdUtenteConLock(ID_NEIGHBOR))
                .thenReturn(Optional.of(neighbor));

        richiesta = new Richiesta();
        richiesta.setIdRichiesta(ID_RICHIESTA);
        richiesta.setCodiceRichiesta("REQ-03062027-0120");
        richiesta.setTipologiaCommissione("Ritiro spesa");
        richiesta.setDescrizione("Ritiro di una spesa già preparata");
        richiesta.setLuogoRitiro("Via Roma 123, Salerno");
        richiesta.setLuogoConsegna("Via Verdi 456, Salerno");
        richiesta.setDataRitiro(LocalDateTime.of(2027, 6, 3, 10, 0));
        richiesta.setDataConsegna(LocalDateTime.of(2027, 6, 3, 11, 0));
        richiesta.setInizioFasciaRitiro(LocalDateTime.of(2027, 6, 3, 10, 0));
        richiesta.setFineFasciaRitiro(LocalDateTime.of(2027, 6, 3, 11, 0));
        richiesta.setInizioFasciaConsegna(LocalDateTime.of(2027, 6, 3, 11, 0));
        richiesta.setFineFasciaConsegna(LocalDateTime.of(2027, 6, 3, 12, 0));
        richiesta.setIdComunita(ID_COMUNITA);
        richiesta.setIdBeneficiario(ID_BENEFICIARIO);
        richiesta.setStato(StatoRichiesta.IN_ATTESA);

        beneficiario = new Beneficiario();
        beneficiario.setIdUtente(ID_BENEFICIARIO);
        beneficiario.setIdComunita(richiesta.getIdComunita());
        beneficiario.setNome("Ada");
        beneficiario.setCognome("Rossi");
    }

    @Test
    void TC_NB_06_4_esponeSoloDettagliParzialiPrimaDellAccettazione() {

        when(richiestaDAO.trovaPerId(ID_RICHIESTA))
                .thenReturn(Optional.of(richiesta));

        RichiestaDettaglioParzialeDTO dettagli =
                richiestaService.ottieniDettagliParziali(
                        ID_RICHIESTA,
                        autenticazioneNeighbor
                );

        assertEquals("REQ-03062027-0120", dettagli.codiceRichiesta());
        assertFalse(dettagli.luogoRitiro().contains("123"));
        assertFalse(dettagli.luogoConsegna().contains("456"));

        verify(richiestaDAO, never())
                .assegnaNeighbor(any(), any());
    }

    @Test
    void accettazioneRiuscitaAssegnaRichiestaERichiedeNotificaConOracoloApprovato() {

        when(richiestaDAO.trovaPerId(ID_RICHIESTA))
                .thenReturn(Optional.of(richiesta));

        when(richiestaDAO.assegnaNeighbor(ID_RICHIESTA, ID_NEIGHBOR))
                .thenAnswer(invocazione -> {
                    richiesta.setIdNeighbor(ID_NEIGHBOR);
                    richiesta.setStato(StatoRichiesta.ACCETTATA);
                    return true;
                });

        when(beneficiarioDAO.trovaPerIdUtente(ID_BENEFICIARIO))
                .thenReturn(Optional.of(beneficiario));

        when(notificaService.creaNotifica(any(Notifica.class)))
                .thenReturn(EsitoInvioNotifica.CREATA);

        RichiestaDettaglioCompletoDTO dettagli =
                richiestaService.accettaRichiesta(
                        ID_RICHIESTA,
                        autenticazioneNeighbor
                );

        assertEquals("Via Roma 123, Salerno", dettagli.luogoRitiro());
        assertEquals("Via Verdi 456, Salerno", dettagli.luogoConsegna());
        assertEquals(LocalDateTime.of(2027, 6, 3, 10, 0), dettagli.dataRitiro());
        assertEquals(LocalDateTime.of(2027, 6, 3, 10, 0), dettagli.inizioFasciaRitiro());
        assertEquals(LocalDateTime.of(2027, 6, 3, 11, 0), dettagli.fineFasciaRitiro());
        assertEquals(LocalDateTime.of(2027, 6, 3, 11, 0), dettagli.inizioFasciaConsegna());
        assertEquals(LocalDateTime.of(2027, 6, 3, 12, 0), dettagli.fineFasciaConsegna());
        assertEquals("Ada", dettagli.nomeBeneficiario());
        assertEquals("Rossi", dettagli.cognomeBeneficiario());

        ArgumentCaptor<Notifica> notifica =
                ArgumentCaptor.forClass(Notifica.class);

        verify(notificaService).creaNotifica(notifica.capture());

        assertEquals(
                TipoNotifica.RICHIESTA_ACCETTATA,
                notifica.getValue().getTipoNotifica()
        );

        assertEquals(
                ID_BENEFICIARIO,
                notifica.getValue().getIdDestinatario()
        );

        assertEquals(
                "Richiesta accettata da NomeNeighbor",
                notifica.getValue().getTitolo()
        );

        assertEquals(
                "La tua richiesta è stata accettata",
                notifica.getValue().getTesto()
        );

        assertEquals(StatoRichiesta.ACCETTATA, richiesta.getStato());
        assertEquals(ID_NEIGHBOR, richiesta.getIdNeighbor());
    }

    @Test
    void accettazioneRipetutaSuRichiestaAccettataDalloStessoNeighborEIdempotente() {
        richiesta.setStato(StatoRichiesta.ACCETTATA);
        richiesta.setIdNeighbor(ID_NEIGHBOR);

        when(richiestaDAO.trovaPerId(ID_RICHIESTA))
                .thenReturn(Optional.of(richiesta));
        when(beneficiarioDAO.trovaPerIdUtente(ID_BENEFICIARIO))
                .thenReturn(Optional.of(beneficiario));

        RichiestaDettaglioCompletoDTO dettagli =
                richiestaService.accettaRichiesta(
                        ID_RICHIESTA,
                        autenticazioneNeighbor
                );

        assertEquals("Via Roma 123, Salerno", dettagli.luogoRitiro());
        assertEquals("Ada", dettagli.nomeBeneficiario());
        assertEquals("Rossi", dettagli.cognomeBeneficiario());
        assertEquals(StatoRichiesta.ACCETTATA, richiesta.getStato());
        assertEquals(ID_NEIGHBOR, richiesta.getIdNeighbor());

        verify(richiestaDAO, never()).assegnaNeighbor(any(), any());
        verify(notificaService, never()).creaNotifica(any(Notifica.class));
    }

    @Test
    void rifiutaNuovaAccettazioneDopoAnnullamentoSenzaEsporreDettagliCompleti() {
        richiesta.setStato(StatoRichiesta.ANNULLATA);
        richiesta.setIdNeighbor(ID_NEIGHBOR);

        when(richiestaDAO.trovaPerId(ID_RICHIESTA))
                .thenReturn(Optional.of(richiesta));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> richiestaService.accettaRichiesta(
                        ID_RICHIESTA,
                        autenticazioneNeighbor
                )
        );

        assertEquals(409, exception.getStatusCode().value());
        assertEquals(StatoRichiesta.ANNULLATA, richiesta.getStato());
        assertEquals(ID_NEIGHBOR, richiesta.getIdNeighbor());
        verify(richiestaDAO, never()).assegnaNeighbor(any(), any());
        verify(beneficiarioDAO, never()).trovaPerIdUtente(ID_BENEFICIARIO);
        verify(notificaService, never()).creaNotifica(any(Notifica.class));
    }

    @ParameterizedTest
    @EnumSource(
            value = StatoRichiesta.class,
            names = {"IN_ATTESA", "RITIRATA", "CONSEGNATA", "COMPLETATA"}
    )
    void rifiutaAccettazioneRipetutaSeStatoNonCoerenteConAssegnazionePrecedente(
            StatoRichiesta stato
    ) {
        richiesta.setStato(stato);
        richiesta.setIdNeighbor(ID_NEIGHBOR);

        when(richiestaDAO.trovaPerId(ID_RICHIESTA))
                .thenReturn(Optional.of(richiesta));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> richiestaService.accettaRichiesta(
                        ID_RICHIESTA,
                        autenticazioneNeighbor
                )
        );

        assertEquals(409, exception.getStatusCode().value());
        assertEquals(stato, richiesta.getStato());
        assertEquals(ID_NEIGHBOR, richiesta.getIdNeighbor());
        verify(richiestaDAO, never()).assegnaNeighbor(any(), any());
        verify(beneficiarioDAO, never()).trovaPerIdUtente(ID_BENEFICIARIO);
        verify(notificaService, never()).creaNotifica(any(Notifica.class));
    }

    @Test
    void accettazioneGiaEseguitaDaUnAltroTentativoNonDuplicaLaNotifica() {
        Richiesta richiestaAccettata = new Richiesta();
        richiestaAccettata.setIdRichiesta(ID_RICHIESTA);
        richiestaAccettata.setCodiceRichiesta(richiesta.getCodiceRichiesta());
        richiestaAccettata.setTipologiaCommissione(richiesta.getTipologiaCommissione());
        richiestaAccettata.setDescrizione(richiesta.getDescrizione());
        richiestaAccettata.setLuogoRitiro(richiesta.getLuogoRitiro());
        richiestaAccettata.setLuogoConsegna(richiesta.getLuogoConsegna());
        richiestaAccettata.setIdComunita(ID_COMUNITA);
        richiestaAccettata.setIdBeneficiario(ID_BENEFICIARIO);
        richiestaAccettata.setIdNeighbor(ID_NEIGHBOR);
        richiestaAccettata.setStato(StatoRichiesta.ACCETTATA);

        when(richiestaDAO.trovaPerId(ID_RICHIESTA))
                .thenReturn(Optional.of(richiesta), Optional.of(richiestaAccettata));
        when(richiestaDAO.assegnaNeighbor(ID_RICHIESTA, ID_NEIGHBOR))
                .thenReturn(false);
        when(beneficiarioDAO.trovaPerIdUtente(ID_BENEFICIARIO))
                .thenReturn(Optional.of(beneficiario));

        RichiestaDettaglioCompletoDTO dettagli =
                richiestaService.accettaRichiesta(
                        ID_RICHIESTA,
                        autenticazioneNeighbor
                );

        assertEquals("Via Roma 123, Salerno", dettagli.luogoRitiro());
        assertEquals(StatoRichiesta.IN_ATTESA, richiesta.getStato());
        assertNull(richiesta.getIdNeighbor());
        assertEquals(StatoRichiesta.ACCETTATA, richiestaAccettata.getStato());
        assertEquals(ID_NEIGHBOR, richiestaAccettata.getIdNeighbor());
        verify(richiestaDAO).assegnaNeighbor(ID_RICHIESTA, ID_NEIGHBOR);
        verify(notificaService, never()).creaNotifica(any(Notifica.class));
    }

    @Test
    void negaDettagliCompletiDopoAnnullamentoSenzaRecuperareIlBeneficiario() {
        richiesta.setStato(StatoRichiesta.ANNULLATA);
        richiesta.setIdNeighbor(ID_NEIGHBOR);

        when(richiestaDAO.trovaPerId(ID_RICHIESTA))
                .thenReturn(Optional.of(richiesta));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> richiestaService.ottieniDettagliCompleti(
                        ID_RICHIESTA,
                        autenticazioneNeighbor
                )
        );

        assertEquals(409, exception.getStatusCode().value());
        verify(beneficiarioDAO, never()).trovaPerIdUtente(ID_BENEFICIARIO);
    }

    @ParameterizedTest
    @EnumSource(
            value = StatoRichiesta.class,
            names = {"ACCETTATA", "RITIRATA", "CONSEGNATA", "COMPLETATA"}
    )
    void assegnatarioAccedeAiDettagliCompletiNelleFasiOperative(
            StatoRichiesta stato
    ) {
        richiesta.setStato(stato);
        richiesta.setIdNeighbor(ID_NEIGHBOR);

        when(richiestaDAO.trovaPerId(ID_RICHIESTA))
                .thenReturn(Optional.of(richiesta));
        when(beneficiarioDAO.trovaPerIdUtente(ID_BENEFICIARIO))
                .thenReturn(Optional.of(beneficiario));

        RichiestaDettaglioCompletoDTO dettagli =
                richiestaService.ottieniDettagliCompleti(
                        ID_RICHIESTA,
                        autenticazioneNeighbor
                );

        assertEquals("Ada", dettagli.nomeBeneficiario());
        assertEquals("Rossi", dettagli.cognomeBeneficiario());
    }

    @Test
    void TC_NB_06_2_bloccaIlNeighborNonPiuVerificatoSenzaAssegnazioneONotifica() {

        neighbor.setStatoNeighbor(StatoNeighbor.IN_ATTESA_DI_VERIFICA);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> richiestaService.accettaRichiesta(
                        ID_RICHIESTA,
                        autenticazioneNeighbor
                )
        );

        assertEquals(403, exception.getStatusCode().value());

        verify(richiestaDAO, never())
                .assegnaNeighbor(any(), any());

        verify(notificaService, never())
                .creaNotifica(any(Notifica.class));

        assertEquals(StatoRichiesta.IN_ATTESA, richiesta.getStato());
        assertNull(richiesta.getIdNeighbor());
    }

    @Test
    void TC_NB_06_6_nonNotificaQuandoLaRichiestaNonEpiuDisponibile() {

        when(richiestaDAO.trovaPerId(ID_RICHIESTA))
                .thenReturn(Optional.of(richiesta));

        when(richiestaDAO.assegnaNeighbor(ID_RICHIESTA, ID_NEIGHBOR))
                .thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> richiestaService.accettaRichiesta(
                        ID_RICHIESTA,
                        autenticazioneNeighbor
                )
        );

        assertEquals(409, exception.getStatusCode().value());

        verify(richiestaDAO)
                .assegnaNeighbor(ID_RICHIESTA, ID_NEIGHBOR);

        verify(notificaService, never())
                .creaNotifica(any(Notifica.class));

        assertEquals(StatoRichiesta.IN_ATTESA, richiesta.getStato());
        assertNull(richiesta.getIdNeighbor());
    }

    @Test
    void negaDettagliCompletiAlNeighborCheNonHaAccettatoLaRichiesta() {

        richiesta.setStato(StatoRichiesta.ACCETTATA);
        richiesta.setIdNeighbor(ID_NEIGHBOR + 1);

        when(richiestaDAO.trovaPerId(ID_RICHIESTA))
                .thenReturn(Optional.of(richiesta));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> richiestaService.ottieniDettagliCompleti(
                        ID_RICHIESTA,
                        autenticazioneNeighbor
                )
        );

        assertEquals(403, exception.getStatusCode().value());

        verify(beneficiarioDAO, never())
                .trovaPerIdUtente(ID_BENEFICIARIO);
    }

    private static Authentication autenticazioneNeighbor(int idUtente) {
        UtenteAutenticato utente = new UtenteAutenticato(
            idUtente,
            "NomeNeighbor",
            "Sintetico",
            "neighbor@example.test",
            "hash-sintetico",
            "NEIGHBOR",
            ID_COMUNITA,
            true
        );
        return UsernamePasswordAuthenticationToken.authenticated(
            utente,
            null,
            utente.getAuthorities()
        );
    }
}
