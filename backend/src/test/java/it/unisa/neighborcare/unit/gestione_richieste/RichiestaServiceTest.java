package it.unisa.neighborcare.unit.gestione_richieste;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.neighborcare.model.dao.BeneficiarioDAO;
import it.unisa.neighborcare.model.dao.NeighborDAO;
import it.unisa.neighborcare.model.dao.RichiestaDAO;
import it.unisa.neighborcare.model.entity.Beneficiario;
import it.unisa.neighborcare.model.entity.Neighbor;
import it.unisa.neighborcare.model.entity.Richiesta;
import it.unisa.neighborcare.model.entity.StatoNeighbor;
import it.unisa.neighborcare.model.entity.StatoRichiesta;
import it.unisa.neighborcare.sottosistemi.gestione_notifiche.service.NotificaService;
import it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.dto.DatiRichiestaDTO;
import it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.service.IAService;
import it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.service.IAServiceNonDisponibileException;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.controller.RichiestaDTO;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.service.LimiteRichiesteRaggiuntoException;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.service.RichiestaService;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.UtenteAutenticato;

@ExtendWith(MockitoExtension.class)
class RichiestaServiceTest {
    private static final int ID_UTENTE = 42;
    private static final int ID_COMUNITA = 7;
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Mock
    private RichiestaDAO richiestaDAO;

    @Mock
    private BeneficiarioDAO beneficiarioDAO;

    @Mock
    private NeighborDAO neighborDAO;

    @Mock
    private NotificaService notificaService;

    @Mock
    private IAService iaService;

    private RichiestaService richiestaService;
    private Authentication authentication;

    @BeforeEach
    void configuraServizioEBeneficiarioAutenticato() {
        richiestaService = new RichiestaService(
            richiestaDAO,
            beneficiarioDAO,
            neighborDAO,
            notificaService,
            iaService
        );
        authentication = autenticazionePerRuolo("BENEFICIARIO");
        Beneficiario beneficiario = new Beneficiario();
        beneficiario.setIdUtente(ID_UTENTE);
        beneficiario.setIdComunita(ID_COMUNITA);
        lenient().when(beneficiarioDAO.trovaPerIdUtente(ID_UTENTE)).thenReturn(Optional.of(beneficiario));
    }

    @Test
    void rifiutaBeneficiarioPerRichiesteInAttesaDellaComunita() {
        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> richiestaService.ottieniRichiesteInAttesaDellaComunita(authentication)
        );
        assertEquals(403, exception.getStatusCode().value());
        verify(richiestaDAO, never()).trovaInAttesaPerComunita(any());
    }

    private static Authentication autenticazionePerRuolo(String ruolo) {
        UtenteAutenticato utenteAutenticato = new UtenteAutenticato(
            ID_UTENTE,
            "Utente",
            "Sintetico",
            "utente@example.test",
            "hash-sintetico",
            ruolo,
            ID_COMUNITA,
            true
        );
        return UsernamePasswordAuthenticationToken.authenticated(
            utenteAutenticato,
            null,
            utenteAutenticato.getAuthorities()
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("casiNonValidi")
    void TC_B_02_rifiutaInputNonValidiSenzaCreareRichieste(
        String idFrame,
        DatiRichiestaDTO dati
    ) {
        assertThrows(
            IllegalArgumentException.class,
            () -> richiestaService.creaRichiesta(dati, authentication),
            idFrame
        );
        verify(richiestaDAO, never()).crea(any(Richiesta.class));
    }

    @Test
    void TC_B_02_15_creaRichiestaInAttesaConCodiceProgressivo() {
        LocalDate dataRitiro = LocalDate.now().plusDays(30);
        String dataRitiroTesto = dataRitiro.format(DATA);
        when(richiestaDAO.prossimoIdRichiesta()).thenReturn(99);
        when(richiestaDAO.crea(any(Richiesta.class))).thenReturn(1);

        Richiesta creata = richiestaService.creaRichiesta(
            datiValidi(dataRitiroTesto, dataRitiroTesto),
            authentication
        );

        ArgumentCaptor<Richiesta> richiestaSalvata = ArgumentCaptor.forClass(Richiesta.class);
        verify(richiestaDAO).crea(richiestaSalvata.capture());
        Richiesta richiesta = richiestaSalvata.getValue();
        assertEquals(
            "REQ-" + dataRitiro.format(DateTimeFormatter.ofPattern("ddMMyyyy")) + "-0099",
            richiesta.getCodiceRichiesta());
        assertEquals(StatoRichiesta.IN_ATTESA, richiesta.getStato());
        assertEquals(ID_UTENTE, richiesta.getIdBeneficiario());
        assertEquals(ID_COMUNITA, richiesta.getIdComunita());
        assertEquals("Ritiro spesa", richiesta.getTipologiaCommissione());
        assertEquals("Via Roma 20, Salerno", richiesta.getLuogoRitiro());
        assertEquals("Via Verdi 15, Salerno", richiesta.getLuogoConsegna());
        assertEquals(richiesta.getCodiceRichiesta(), creata.getCodiceRichiesta());
        verify(beneficiarioDAO).trovaPerIdUtente(ID_UTENTE);
        verify(richiestaDAO).prossimoIdRichiesta();
    }

    @Test
    void accettaFasceInvertiteQuandoLaDataDiRitiroEPrecedenteAllaConsegna() {
        LocalDate dataRitiro = LocalDate.now().plusDays(30);
        LocalDate dataConsegna = dataRitiro.plusDays(1);
        when(richiestaDAO.prossimoIdRichiesta()).thenReturn(100);
        when(richiestaDAO.crea(any(Richiesta.class))).thenReturn(1);

        Richiesta creata = richiestaService.creaRichiesta(
            dati(
                "Ritiro spesa",
                "Ritiro di una spesa già preparata",
                "Via Roma 20, Salerno",
                "Via Verdi 15, Salerno",
                dataRitiro.format(DATA),
                dataConsegna.format(DATA),
                "10:00 - 11:00",
                "9:00 - 10:00"
            ),
            authentication
        );

        assertEquals(StatoRichiesta.IN_ATTESA, creata.getStato());
        assertEquals(dataRitiro.atTime(10, 0), creata.getInizioFasciaRitiro());
        assertEquals(dataConsegna.atTime(9, 0), creata.getInizioFasciaConsegna());
        verify(richiestaDAO).crea(any(Richiesta.class));
    }

    @Test
    void TC_B_14_9_anteprimaConIAValidaNonPersistePrimaDellaConferma() {
        byte[] audio = {1, 2, 3};
        DatiRichiestaDTO dati = datiValidi(
            LocalDate.now().plusDays(30).format(DATA),
            LocalDate.now().plusDays(30).format(DATA)
        );
        when(iaService.inviaAudio(audio)).thenReturn(dati);

        assertEquals(dati, richiestaService.anteprimaRichiestaConIA(audio, authentication));

        verify(iaService).inviaAudio(audio);
        verify(richiestaDAO, never()).crea(any(Richiesta.class));
        verify(richiestaDAO, never()).prossimoIdRichiesta();
        verify(notificaService, never()).creaNotifica(any());
    }

    @Test
    void TC_B_14_6_rifiutaCampiEstrattiMancantiSenzaPersistenza() {
        byte[] audio = {1, 2, 3};
        DatiRichiestaDTO datiIncompleti = new DatiRichiestaDTO(
            "Ritiro spesa",
            "Ritiro di una spesa già preparata",
            "Via Roma 20, Salerno",
            null,
            LocalDate.now().plusDays(30).format(DATA),
            LocalDate.now().plusDays(30).format(DATA),
            "10:00 - 11:00",
            "11:00 - 12:00"
        );
        when(iaService.inviaAudio(audio)).thenReturn(datiIncompleti);

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> richiestaService.anteprimaRichiestaConIA(audio, authentication)
        );

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, exception.getStatusCode());
        verify(richiestaDAO, never()).crea(any(Richiesta.class));
        verify(richiestaDAO, never()).prossimoIdRichiesta();
        verify(notificaService, never()).creaNotifica(any());
    }

    @Test
    void gestisceIndisponibilitaIACome503SenzaPersistenza() {
        byte[] audio = {1, 2, 3};
        when(iaService.inviaAudio(audio)).thenThrow(new IAServiceNonDisponibileException());

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> richiestaService.anteprimaRichiestaConIA(audio, authentication)
        );

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
        verify(richiestaDAO, never()).crea(any(Richiesta.class));
        verify(richiestaDAO, never()).prossimoIdRichiesta();
        verify(notificaService, never()).creaNotifica(any());
    }

    @Test
    void rifiutaElaborazioneIAPerRuoliDiversiDalBeneficiario() {
        Authentication neighborAuthentication = autenticazionePerRuolo("NEIGHBOR");

        assertThrows(
            SecurityException.class,
            () -> richiestaService.anteprimaRichiestaConIA(new byte[] {1}, neighborAuthentication)
        );

        verifyNoInteractions(iaService);
        verify(richiestaDAO, never()).crea(any(Richiesta.class));
        verify(notificaService, never()).creaNotifica(any());
    }

    @Test
    void TC_B_14_8_salvaLaFasciaOrariaModificataSoloAllaConferma() {
        LocalDate dataRitiro = LocalDate.now().plusDays(30);
        String data = dataRitiro.format(DATA);
        DatiRichiestaDTO dati = new DatiRichiestaDTO(
            "Ritiro spesa",
            "Ritiro di una spesa già preparata",
            "Via Roma 20, Salerno",
            "Via Verdi 15, Salerno",
            data,
            data,
            "17:00 - 18:00",
            "18:00 - 19:00"
        );
        when(richiestaDAO.prossimoIdRichiesta()).thenReturn(99);
        when(richiestaDAO.crea(any(Richiesta.class))).thenReturn(1);

        richiestaService.creaRichiesta(dati, authentication);

        ArgumentCaptor<Richiesta> richiestaSalvata = ArgumentCaptor.forClass(Richiesta.class);
        verify(richiestaDAO).crea(richiestaSalvata.capture());
        assertEquals(dataRitiro.atTime(18, 0), richiestaSalvata.getValue().getInizioFasciaConsegna());
        assertEquals(dataRitiro.atTime(19, 0), richiestaSalvata.getValue().getFineFasciaConsegna());
    }

    @Test
    void generaIdentificativoConIlContatoreMassimoConsentito() {
        LocalDate dataRitiro = LocalDate.now().plusDays(30);
        String dataRitiroTesto = dataRitiro.format(DATA);
        when(richiestaDAO.prossimoIdRichiesta()).thenReturn(9999);
        when(richiestaDAO.crea(any(Richiesta.class))).thenReturn(1);

        Richiesta creata = richiestaService.creaRichiesta(
            datiValidi(dataRitiroTesto, dataRitiroTesto),
            authentication
        );

        assertEquals(
            "REQ-" + dataRitiro.format(DateTimeFormatter.ofPattern("ddMMyyyy")) + "-9999",
            creata.getCodiceRichiesta()
        );
        verify(richiestaDAO).crea(any(Richiesta.class));
    }

    @Test
    void rifiutaRichiestaOltreIlContatoreMassimoSenzaPersistenza() {
        LocalDate dataRitiro = LocalDate.now().plusDays(30);
        String dataRitiroTesto = dataRitiro.format(DATA);
        when(richiestaDAO.prossimoIdRichiesta()).thenReturn(10000);

        assertThrows(
            LimiteRichiesteRaggiuntoException.class,
            () -> richiestaService.creaRichiesta(
                datiValidi(dataRitiroTesto, dataRitiroTesto),
                authentication
            )
        );

        verify(richiestaDAO, never()).crea(any(Richiesta.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "Ritiro spesa",
        "Ritiro beni predisposti",
        "Piccola commissione personale",
        "Altro"
    })
    void accettaLeTipologiePrevisteDalModulo(String tipologia) {
        LocalDate dataRitiro = LocalDate.now().plusDays(30);
        when(richiestaDAO.prossimoIdRichiesta()).thenReturn(1);
        when(richiestaDAO.crea(any(Richiesta.class))).thenReturn(1);
        DatiRichiestaDTO dati = datiValidi(dataRitiro.format(DATA), dataRitiro.format(DATA));
        dati = new DatiRichiestaDTO(
            tipologia,
            dati.descrizione(),
            dati.luogoRitiro(),
            dati.luogoConsegna(),
            dati.dataRitiro(),
            dati.dataConsegna(),
            dati.fasciaOrariaRitiro(),
            dati.fasciaOrariaConsegna()
        );

        assertEquals(
            tipologia,
            richiestaService.creaRichiesta(dati, authentication).getTipologiaCommissione()
        );
    }

    @Test
    void restituisceRichiesteDelBeneficiarioAutenticato() {
        int idNeighbor = 84;
        Richiesta assegnata = new Richiesta();
        assegnata.setIdRichiesta(1);
        assegnata.setCodiceRichiesta("REQ-23052027-0099");
        assegnata.setTipologiaCommissione("Ritiro spesa");
        assegnata.setDescrizione("Ritiro di una spesa già preparata");
        assegnata.setLuogoRitiro("Via Roma 20, Salerno");
        assegnata.setLuogoConsegna("Via Verdi 15, Salerno");
        assegnata.setIdBeneficiario(ID_UTENTE);
        assegnata.setIdNeighbor(idNeighbor);
        assegnata.setStato(StatoRichiesta.ACCETTATA);
        Richiesta nonAssegnata = new Richiesta();
        nonAssegnata.setIdRichiesta(2);
        nonAssegnata.setCodiceRichiesta("REQ-24052027-0100");
        nonAssegnata.setIdBeneficiario(ID_UTENTE);
        nonAssegnata.setStato(StatoRichiesta.IN_ATTESA);

        Neighbor neighbor = new Neighbor();
        neighbor.setIdUtente(idNeighbor);
        neighbor.setNome("Luca");
        neighbor.setCognome("Bianchi");
        when(neighborDAO.trovaPerIdUtente(idNeighbor)).thenReturn(Optional.of(neighbor));
        when(richiestaDAO.trovaPerBeneficiario(ID_UTENTE))
            .thenReturn(List.of(assegnata, nonAssegnata));

        List<RichiestaDTO> richieste = richiestaService.ottieniRichiesteBeneficiario(authentication);

        assertEquals(2, richieste.size());
        assertEquals("Luca", richieste.get(0).nomeNeighbor());
        assertEquals("Bianchi", richieste.get(0).cognomeNeighbor());
        assertEquals(StatoRichiesta.ACCETTATA.name(), richieste.get(0).stato());
        assertNull(richieste.get(1).nomeNeighbor());
        assertNull(richieste.get(1).cognomeNeighbor());
        verify(richiestaDAO).trovaPerBeneficiario(ID_UTENTE);
        verify(neighborDAO).trovaPerIdUtente(idNeighbor);
    }

    @Test
    void restituisceRichiesteAssegnateAlNeighborVerificato() {
        Authentication neighborAuthentication = autenticazionePerRuolo("NEIGHBOR");
        Neighbor neighbor = new Neighbor();
        neighbor.setIdUtente(ID_UTENTE);
        neighbor.setIdComunita(ID_COMUNITA);
        neighbor.setStatoNeighbor(StatoNeighbor.VERIFICATO);
        Richiesta richiesta = new Richiesta();
        richiesta.setIdNeighbor(ID_UTENTE);
        when(neighborDAO.trovaPerIdUtente(ID_UTENTE)).thenReturn(Optional.of(neighbor));
        when(richiestaDAO.trovaPerNeighbor(ID_UTENTE)).thenReturn(List.of(richiesta));

        assertEquals(
            List.of(richiesta),
            richiestaService.ottieniRichiesteAssegnate(neighborAuthentication)
        );
        verify(richiestaDAO).trovaPerNeighbor(ID_UTENTE);
    }

    @Test
    void rifiutaLaConsultazioneDelleAssegnatePerUnBeneficiario() {
        assertThrows(
            ResponseStatusException.class,
            () -> richiestaService.ottieniRichiesteAssegnate(authentication)
        );
        verify(richiestaDAO, never()).trovaPerNeighbor(any());
    }

    @Test
    void rendeDisponibiliAllaComunitaLeRichiesteInAttesa() {
        Richiesta richiesta = new Richiesta();
        richiesta.setStato(StatoRichiesta.IN_ATTESA);
        when(richiestaDAO.trovaInAttesaPerComunita(ID_COMUNITA)).thenReturn(List.of(richiesta));
        Authentication neighborAuthentication = autenticazionePerRuolo("NEIGHBOR");
        Neighbor neighbor = new Neighbor();
        neighbor.setIdUtente(ID_UTENTE);
        neighbor.setIdComunita(ID_COMUNITA);
        neighbor.setStatoNeighbor(StatoNeighbor.VERIFICATO);
        when(neighborDAO.trovaPerIdUtente(ID_UTENTE)).thenReturn(Optional.of(neighbor));

        assertEquals(
            List.of(richiesta),
            richiestaService.ottieniRichiesteInAttesaDellaComunita(neighborAuthentication)
        );
        verify(richiestaDAO).trovaInAttesaPerComunita(ID_COMUNITA);
    }

    @ParameterizedTest(name = "TC_NB_06.5 rifiuta id richiesta {0}")
    @NullSource
    @ValueSource(ints = {0, -1})
    void TC_NB_06_5_rifiutaIdRichiestaNonValidoSenzaModifiche(Integer idRichiesta) {
        Authentication neighborAuthentication = autenticazionePerRuolo("NEIGHBOR");
        Neighbor neighbor = new Neighbor();
        neighbor.setIdUtente(ID_UTENTE);
        neighbor.setIdComunita(ID_COMUNITA);
        neighbor.setStatoNeighbor(StatoNeighbor.VERIFICATO);
        when(neighborDAO.trovaPerIdUtente(ID_UTENTE)).thenReturn(Optional.of(neighbor));
        when(neighborDAO.trovaPerIdUtenteConLock(ID_UTENTE)).thenReturn(Optional.of(neighbor));

        ResponseStatusException dettagliException = assertThrows(
            ResponseStatusException.class,
            () -> richiestaService.ottieniDettagliParziali(idRichiesta, neighborAuthentication)
        );
        assertEquals(400, dettagliException.getStatusCode().value());
        assertTrue(dettagliException.getReason().contains("Richiesta non selezionata"));

        ResponseStatusException accettazioneException = assertThrows(
            ResponseStatusException.class,
            () -> richiestaService.accettaRichiesta(idRichiesta, neighborAuthentication)
        );
        assertEquals(400, accettazioneException.getStatusCode().value());
        assertTrue(accettazioneException.getReason().contains("Richiesta non selezionata"));

        verify(neighborDAO).trovaPerIdUtente(ID_UTENTE);
        verify(neighborDAO).trovaPerIdUtenteConLock(ID_UTENTE);
        verifyNoInteractions(richiestaDAO, beneficiarioDAO);
        verify(notificaService, never()).creaNotifica(any());
    }

    private static Stream<Arguments> casiNonValidi() {
        LocalDate dataFutura = LocalDate.now().plusDays(30);
        String dataFuturaTesto = dataFutura.format(DATA);
        String dataPassata = LocalDate.now().minusDays(1).format(DATA);
        String dataPrecedente = dataFutura.minusDays(1).format(DATA);
        String descrizioneLunga = "x".repeat(1030);

        return Stream.of(
            Arguments.of(
                "TC_B_02.1",
                dati(null, "Ritiro di una spesa già preparata", "Via Roma 20, Salerno",
                    "Via Verdi 15, Salerno", dataFuturaTesto, dataFuturaTesto,
                    "10:00 - 11:00", "11:00 - 12:00")
            ),
            Arguments.of(
                "TC_B_02.2",
                dati("Ritiro spesa", "Spesa", "Via Roma 20, Salerno",
                    "Via Verdi 15, Salerno", dataFuturaTesto, dataFuturaTesto,
                    "10:00 - 11:00", "11:00 - 12:00")
            ),
            Arguments.of(
                "TC_B_02.3",
                dati("Ritiro spesa", descrizioneLunga, "Via Roma 20, Salerno",
                    "Via Verdi 15, Salerno", dataFuturaTesto, dataFuturaTesto,
                    "10:00 - 11:00", "11:00 - 12:00")
            ),
            Arguments.of(
                "TC_B_02.4",
                dati("Ritiro spesa", "         ", "Via Roma 20, Salerno",
                    "Via Verdi 15, Salerno", dataFuturaTesto, dataFuturaTesto,
                    "10:00 - 11:00", "11:00 - 12:00")
            ),
            Arguments.of(
                "TC_B_02.5",
                dati("Ritiro spesa", "Ritiro di una spesa già preparata", null,
                    "Via Verdi 15, Salerno", dataFuturaTesto, dataFuturaTesto,
                    "10:00 - 11:00", "11:00 - 12:00")
            ),
            Arguments.of(
                "TC_B_02.6",
                dati("Ritiro spesa", "Ritiro di una spesa già preparata", "Via Roma",
                    "Via Verdi 15, Salerno", dataFuturaTesto, dataFuturaTesto,
                    "10:00 - 11:00", "11:00 - 12:00")
            ),
            Arguments.of(
                "TC_B_02.7",
                dati("Ritiro spesa", "Ritiro di una spesa già preparata", "Via Roma 20, Salerno",
                    null, dataFuturaTesto, dataFuturaTesto,
                    "10:00 - 11:00", "11:00 - 12:00")
            ),
            Arguments.of(
                "TC_B_02.8",
                dati("Ritiro spesa", "Ritiro di una spesa già preparata", "Via Roma 20, Salerno",
                    "Via Verdi", dataFuturaTesto, dataFuturaTesto,
                    "10:00 - 11:00", "11:00 - 12:00")
            ),
            Arguments.of(
                "TC_B_02.9",
                dati("Ritiro spesa", "Ritiro di una spesa già preparata", "Via Roma 20, Salerno",
                    "Via Verdi 15, Salerno", "2027-05-23", dataFuturaTesto,
                    "10:00 - 11:00", "11:00 - 12:00")
            ),
            Arguments.of(
                "TC_B_02.10",
                dati("Ritiro spesa", "Ritiro di una spesa già preparata", "Via Roma 20, Salerno",
                    "Via Verdi 15, Salerno", dataPassata, dataFuturaTesto,
                    "10:00 - 11:00", "11:00 - 12:00")
            ),
            Arguments.of(
                "TC_B_02.11",
                dati("Ritiro spesa", "Ritiro di una spesa già preparata", "Via Roma 20, Salerno",
                    "Via Verdi 15, Salerno", dataFuturaTesto, null,
                    "10:00 - 11:00", "11:00 - 12:00")
            ),
            Arguments.of(
                "TC_B_02.12",
                dati("Ritiro spesa", "Ritiro di una spesa già preparata", "Via Roma 20, Salerno",
                    "Via Verdi 15, Salerno", dataFuturaTesto, dataPrecedente,
                    "10:00 - 11:00", "11:00 - 12:00")
            ),
            Arguments.of(
                "TC_B_02.13",
                dati("Ritiro spesa", "Ritiro di una spesa già preparata", "Via Roma 20, Salerno",
                    "Via Verdi 15, Salerno", dataFuturaTesto, dataFuturaTesto,
                    null, "11:00 - 12:00")
            ),
            Arguments.of(
                "TC_B_02.14",
                dati("Ritiro spesa", "Ritiro di una spesa già preparata", "Via Roma 20, Salerno",
                    "Via Verdi 15, Salerno", dataFuturaTesto, dataFuturaTesto,
                    "10:00 - 11:00", "9:00 - 10:00")
            ),
            Arguments.of(
                "TC_B_02.11 - data consegna vuota",
                dati("Ritiro spesa", "Ritiro di una spesa già preparata", "Via Roma 20, Salerno",
                    "Via Verdi 15, Salerno", dataFuturaTesto, "",
                    "10:00 - 11:00", "11:00 - 12:00")
            ),
            Arguments.of(
                "TC_B_02.11 - data consegna con soli spazi",
                dati("Ritiro spesa", "Ritiro di una spesa già preparata", "Via Roma 20, Salerno",
                    "Via Verdi 15, Salerno", dataFuturaTesto, "   ",
                    "10:00 - 11:00", "11:00 - 12:00")
            )
        );
    }

    private static DatiRichiestaDTO datiValidi(String dataRitiro, String dataConsegna) {
        return dati(
            "Ritiro spesa",
            "Ritiro di una spesa già preparata",
            "Via Roma 20, Salerno",
            "Via Verdi 15, Salerno",
            dataRitiro,
            dataConsegna,
            "10:00 - 11:00",
            "11:00 - 12:00"
        );
    }

    private static DatiRichiestaDTO dati(
        String tipologia,
        String descrizione,
        String luogoRitiro,
        String luogoConsegna,
        String dataRitiro,
        String dataConsegna,
        String fasciaRitiro,
        String fasciaConsegna
    ) {
        return new DatiRichiestaDTO(
            tipologia,
            descrizione,
            luogoRitiro,
            luogoConsegna,
            dataRitiro,
            dataConsegna,
            fasciaRitiro,
            fasciaConsegna
        );
    }
}
