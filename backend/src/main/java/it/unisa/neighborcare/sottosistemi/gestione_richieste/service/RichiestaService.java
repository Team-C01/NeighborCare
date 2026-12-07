package it.unisa.neighborcare.sottosistemi.gestione_richieste.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
import it.unisa.neighborcare.sottosistemi.gestione_richieste.controller.RichiestaDTO;
import it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.dto.DatiRichiestaDTO;
import it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.service.DatiIAInvalidiException;
import it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.service.IAService;
import it.unisa.neighborcare.sottosistemi.gestione_servizi_esterni.service.IAServiceNonDisponibileException;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.RuoloUtente;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.UtenteAutenticato;

@Service
public class RichiestaService {
    private static final DateTimeFormatter DATA_CODICE = DateTimeFormatter.ofPattern("ddMMyyyy");
    private static final Set<String> TIPOLOGIE = Set.of(
        "Ritiro spesa",
        "Ritiro beni predisposti",
        "Piccola commissione personale",
        "Altro"
    );

    private final RichiestaDAO richiestaDAO;
    private final BeneficiarioDAO beneficiarioDAO;
    private final NeighborDAO neighborDAO;
    private final NotificaService notificaService;
    private final IAService iaService;
    private final Clock clock;
    private final ValidatoreCampo obbligatorio = creaValidatore(new CampoObbligatorioStrategy());
    private final ValidatoreCampo descrizione = creaValidatore(new DescrizioneValidationStrategy());
    private final ValidatoreCampo indirizzo = creaValidatore(new IndirizzoValidationStrategy());
    private final ValidatoreCampo data = creaValidatore(new DataValidationStrategy());
    private final ValidatoreCampo fasciaOraria = creaValidatore(new FasciaOrariaValidationStrategy());

    @Autowired
    public RichiestaService(
        RichiestaDAO richiestaDAO,
        BeneficiarioDAO beneficiarioDAO,
        NeighborDAO neighborDAO,
        NotificaService notificaService,
        IAService iaService
    ) {
        this(richiestaDAO, beneficiarioDAO, neighborDAO, notificaService, iaService, Clock.systemDefaultZone());
    }

    public RichiestaService(
        RichiestaDAO richiestaDAO,
        BeneficiarioDAO beneficiarioDAO,
        NeighborDAO neighborDAO,
        NotificaService notificaService
    ) {
        this(richiestaDAO, beneficiarioDAO, neighborDAO, notificaService, null, Clock.systemDefaultZone());
    }

    RichiestaService(RichiestaDAO richiestaDAO, BeneficiarioDAO beneficiarioDAO, Clock clock) {
        this(richiestaDAO, beneficiarioDAO, null, null, null, clock);
    }

    public RichiestaService(RichiestaDAO richiestaDAO, BeneficiarioDAO beneficiarioDAO) {
        this(richiestaDAO, beneficiarioDAO, null, null, null, Clock.systemDefaultZone());
    }

    private RichiestaService(
        RichiestaDAO richiestaDAO,
        BeneficiarioDAO beneficiarioDAO,
        NeighborDAO neighborDAO,
        NotificaService notificaService,
        IAService iaService,
        Clock clock
    ) {
        this.richiestaDAO = richiestaDAO;
        this.beneficiarioDAO = beneficiarioDAO;
        this.neighborDAO = neighborDAO;
        this.notificaService = notificaService;
        this.iaService = iaService;
        this.clock = clock;
    }

    public DatiRichiestaDTO anteprimaRichiestaConIA(byte[] audio, Authentication authentication) {
        UtenteAutenticato utente = utenteAutenticato(authentication);
        if (utente == null || !RuoloUtente.BENEFICIARIO.equals(utente.getRuolo())) {
            throw new SecurityException("Solo un Beneficiario può elaborare una richiesta vocale");
        }
        beneficiarioDAO.trovaPerIdUtente(utente.getIdUtente())
            .filter(beneficiario -> beneficiario.getIdComunita().equals(utente.getIdComunita()))
            .orElseThrow(() -> new SecurityException("Beneficiario o comunità non valida"));
        if (iaService == null) {
            throw new IllegalStateException("Servizio IA non configurato");
        }

        DatiRichiestaDTO dati;
        try {
            dati = iaService.inviaAudio(audio);
            valida(dati);
        } catch (DatiIAInvalidiException | IllegalArgumentException errore) {
            throw new ResponseStatusException(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "L'audio è incomprensibile o contiene campi mancanti/non validi"
            );
        } catch (IAServiceNonDisponibileException errore) {
            throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Il servizio IA non è al momento disponibile"
            );
        }
        return dati;
    }

    public Richiesta creaRichiesta(DatiRichiestaDTO dati, Authentication authentication) {
        UtenteAutenticato utente = utenteAutenticato(authentication);
        if (utente == null || !RuoloUtente.BENEFICIARIO.equals(utente.getRuolo())) {
            throw new SecurityException("Solo un Beneficiario può creare richieste");
        }
        beneficiarioDAO.trovaPerIdUtente(utente.getIdUtente())
            .filter(beneficiario -> beneficiario.getIdComunita().equals(utente.getIdComunita()))
            .orElseThrow(() -> new SecurityException("Beneficiario o comunità non valida"));

        valida(dati);

        LocalDate dataRitiro = parseData(dati.dataRitiro());
        LocalDate dataConsegna = parseData(dati.dataConsegna());
        LocalTime inizioRitiro = inizioFascia(dati.fasciaOrariaRitiro());
        LocalTime fineRitiro = fineFascia(dati.fasciaOrariaRitiro());
        LocalTime inizioConsegna = inizioFascia(dati.fasciaOrariaConsegna());
        LocalTime fineConsegna = fineFascia(dati.fasciaOrariaConsegna());

        String dataCodice = dataRitiro.format(DATA_CODICE);
        String prefisso = "REQ-" + dataCodice + "-";
        int numero = richiestaDAO.prossimoIdRichiesta();
        if (numero > 9999) {
            throw new LimiteRichiesteRaggiuntoException();
        }
        if (numero < 1) {
            throw new IllegalStateException("Contatore richieste esaurito");
        }
        String codice = prefisso + String.format(Locale.ROOT, "%04d", numero);

        Richiesta richiesta = new Richiesta();
        richiesta.setIdRichiesta(numero);
        richiesta.setCodiceRichiesta(codice);
        richiesta.setTipologiaCommissione(dati.tipologiaCommissione());
        richiesta.setDescrizione(dati.descrizione().trim());
        richiesta.setLuogoRitiro(dati.luogoRitiro().trim());
        richiesta.setLuogoConsegna(dati.luogoConsegna().trim());
        richiesta.setDataRitiro(LocalDateTime.of(dataRitiro, inizioRitiro));
        richiesta.setDataConsegna(LocalDateTime.of(dataConsegna, fineConsegna));
        richiesta.setInizioFasciaRitiro(LocalDateTime.of(dataRitiro, inizioRitiro));
        richiesta.setFineFasciaRitiro(LocalDateTime.of(dataRitiro, fineRitiro));
        richiesta.setInizioFasciaConsegna(LocalDateTime.of(dataConsegna, inizioConsegna));
        richiesta.setFineFasciaConsegna(LocalDateTime.of(dataConsegna, fineConsegna));
        richiesta.setDataCreazione(LocalDateTime.now(clock));
        richiesta.setStato(StatoRichiesta.IN_ATTESA);
        richiesta.setIdComunita(utente.getIdComunita());
        richiesta.setIdBeneficiario(utente.getIdUtente());
        richiestaDAO.crea(richiesta);
        return richiesta;
    }

    public List<RichiestaDTO> ottieniRichiesteBeneficiario(Authentication authentication) {
        UtenteAutenticato utente = utenteAutenticato(authentication);
        if (utente == null || !RuoloUtente.BENEFICIARIO.equals(utente.getRuolo())) {
            throw new SecurityException("Solo un Beneficiario può consultare le proprie richieste");
        }
        return richiestaDAO.trovaPerBeneficiario(utente.getIdUtente()).stream()
            .map(richiesta -> {
                Neighbor neighbor = neighborDella(richiesta);
                return RichiestaDTO.daEntita(
                    richiesta,
                    neighbor == null ? null : neighbor.getNome(),
                    neighbor == null ? null : neighbor.getCognome()
                );
            })
            .toList();
    }

    public List<Richiesta> ottieniRichiesteAssegnate(Authentication authentication) {
        UtenteAutenticato utente = neighborAutenticato(authentication);
        ottieniNeighborVerificato(utente);
        return richiestaDAO.trovaPerNeighbor(utente.getIdUtente());
    }

    public List<Richiesta> ottieniRichiesteInAttesaDellaComunita(Authentication authentication) {
        UtenteAutenticato utente = neighborAutenticato(authentication);
        ottieniNeighborVerificato(utente);
        return richiestaDAO.trovaInAttesaPerComunita(utente.getIdComunita());
    }

    @Transactional(readOnly = true)
    public RichiestaDettaglioParzialeDTO ottieniDettagliParziali(
        Integer idRichiesta,
        Authentication authentication
    ) {
        UtenteAutenticato utente = neighborAutenticato(authentication);
        ottieniNeighborVerificato(utente);
        Richiesta richiesta = richiestaPerComunita(idRichiesta, utente.getIdComunita());
        if (richiesta.getStato() != StatoRichiesta.IN_ATTESA || richiesta.getIdNeighbor() != null) {
            throw nonDisponibile();
        }
        return RichiestaDettaglioParzialeDTO.daEntita(richiesta);
    }

    @Transactional(readOnly = true)
    public RichiestaDettaglioCompletoDTO ottieniDettagliCompleti(
        Integer idRichiesta,
        Authentication authentication
    ) {
        UtenteAutenticato utente = neighborAutenticato(authentication);
        ottieniNeighborVerificato(utente);
        Richiesta richiesta = richiestaPerComunita(idRichiesta, utente.getIdComunita());
        if (!Objects.equals(richiesta.getIdNeighbor(), utente.getIdUtente())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Dettagli disponibili solo al Neighbor assegnatario");
        }
        if (richiesta.getStato() != StatoRichiesta.ACCETTATA
            && richiesta.getStato() != StatoRichiesta.RITIRATA
            && richiesta.getStato() != StatoRichiesta.CONSEGNATA
            && richiesta.getStato() != StatoRichiesta.COMPLETATA) {
            throw nonDisponibile();
        }
        return RichiestaDettaglioCompletoDTO.daEntita(richiesta, beneficiarioDella(richiesta));
    }

    @Transactional
    public RichiestaDettaglioCompletoDTO accettaRichiesta(
        Integer idRichiesta,
        Authentication authentication
    ) {
        UtenteAutenticato utente = neighborAutenticato(authentication);
        Neighbor neighbor = ottieniNeighborVerificatoConLock(utente);
        Richiesta richiesta = richiestaPerComunita(idRichiesta, utente.getIdComunita());
        if (richiesta.getStato() == StatoRichiesta.ACCETTATA
            && Objects.equals(richiesta.getIdNeighbor(), utente.getIdUtente())) {
            return RichiestaDettaglioCompletoDTO.daEntita(richiesta, beneficiarioDella(richiesta));
        }
        if (richiesta.getStato() != StatoRichiesta.IN_ATTESA || richiesta.getIdNeighbor() != null) {
            throw nonDisponibile();
        }
        if (!richiestaDAO.assegnaNeighbor(idRichiesta, utente.getIdUtente())) {
            Richiesta aggiornata = richiestaDAO.trovaPerId(idRichiesta).orElseThrow(this::nonDisponibile);
            if (aggiornata.getStato() == StatoRichiesta.ACCETTATA
                && Objects.equals(aggiornata.getIdNeighbor(), utente.getIdUtente())) {
                return RichiestaDettaglioCompletoDTO.daEntita(aggiornata, beneficiarioDella(aggiornata));
            }
            throw nonDisponibile();
        }

        Beneficiario beneficiario = beneficiarioDella(richiesta);
        Notifica notifica = new Notifica();
        notifica.setTitolo("Richiesta accettata da " + neighbor.getNome());
        notifica.setTesto("La tua richiesta è stata accettata");
        notifica.setTipoNotifica(TipoNotifica.RICHIESTA_ACCETTATA);
        notifica.setIdDestinatario(beneficiario.getIdUtente());
        if (notificaService.creaNotifica(notifica) != EsitoInvioNotifica.CREATA) {
            throw new IllegalStateException("Impossibile creare la notifica di accettazione");
        }

        richiesta.setStato(StatoRichiesta.ACCETTATA);
        richiesta.setIdNeighbor(utente.getIdUtente());
        return RichiestaDettaglioCompletoDTO.daEntita(richiesta, beneficiario);
    }

    private Beneficiario beneficiarioDella(Richiesta richiesta) {
        return beneficiarioDAO.trovaPerIdUtente(richiesta.getIdBeneficiario())
            .filter(elemento -> Objects.equals(elemento.getIdComunita(), richiesta.getIdComunita()))
            .orElseThrow(() -> new IllegalStateException("Beneficiario della richiesta non trovato"));
    }

    private Neighbor neighborDella(Richiesta richiesta) {
        if (richiesta.getIdNeighbor() == null) {
            return null;
        }
        if (neighborDAO == null) {
            throw new IllegalStateException("Recupero Neighbor assegnato non disponibile");
        }
        return neighborDAO.trovaPerIdUtente(richiesta.getIdNeighbor())
            .filter(neighbor -> Objects.equals(neighbor.getIdComunita(), richiesta.getIdComunita()))
            .orElseThrow(() -> new IllegalStateException("Neighbor assegnato alla richiesta non trovato"));
    }

    private Richiesta richiestaPerComunita(Integer idRichiesta, Integer idComunita) {
        if (idRichiesta == null || idRichiesta <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Richiesta non selezionata");
        }
        Richiesta richiesta = richiestaDAO.trovaPerId(idRichiesta)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Richiesta non trovata"));
        if (!Objects.equals(richiesta.getIdComunita(), idComunita)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Richiesta non trovata");
        }
        return richiesta;
    }

    private Neighbor ottieniNeighborVerificato(UtenteAutenticato utente) {
        if (neighborDAO == null) {
            throw new IllegalStateException("Verifica Neighbor non disponibile");
        }
        return neighborDAO.trovaPerIdUtente(utente.getIdUtente())
            .filter(neighbor -> neighbor.getStatoNeighbor() == StatoNeighbor.VERIFICATO
                && Objects.equals(neighbor.getIdComunita(), utente.getIdComunita()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Neighbor non verificato"));
    }

    private Neighbor ottieniNeighborVerificatoConLock(UtenteAutenticato utente) {
        if (neighborDAO == null) {
            throw new IllegalStateException("Verifica Neighbor non disponibile");
        }
        return neighborDAO.trovaPerIdUtenteConLock(utente.getIdUtente())
            .filter(neighbor -> neighbor.getStatoNeighbor() == StatoNeighbor.VERIFICATO
                && Objects.equals(neighbor.getIdComunita(), utente.getIdComunita()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Neighbor non verificato"));
    }

    private UtenteAutenticato neighborAutenticato(Authentication authentication) {
        UtenteAutenticato utente = utenteAutenticato(authentication);
        if (utente == null || !RuoloUtente.NEIGHBOR.equals(utente.getRuolo())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo un Neighbor può accedere alla richiesta");
        }
        return utente;
    }

    private ResponseStatusException nonDisponibile() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "La richiesta non è più disponibile");
    }

    private void valida(DatiRichiestaDTO dati) {
        if (dati == null) {
            throw new IllegalArgumentException("Dati richiesta mancanti");
        }
        if (!obbligatorio.eseguiValidazione(dati.tipologiaCommissione())
            || !TIPOLOGIE.contains(dati.tipologiaCommissione())) {
            throw new IllegalArgumentException("Tipologia commissione non valida");
        }
        if (!obbligatorio.eseguiValidazione(dati.descrizione())
            || !descrizione.eseguiValidazione(dati.descrizione())) {
            throw new IllegalArgumentException("Descrizione non valida");
        }
        if (!obbligatorio.eseguiValidazione(dati.luogoRitiro())
            || !indirizzo.eseguiValidazione(dati.luogoRitiro())) {
            throw new IllegalArgumentException("Luogo di ritiro non valido");
        }
        if (!obbligatorio.eseguiValidazione(dati.luogoConsegna())
            || !indirizzo.eseguiValidazione(dati.luogoConsegna())) {
            throw new IllegalArgumentException("Luogo di consegna non valido");
        }
        if (!data.eseguiValidazione(dati.dataRitiro())) {
            throw new IllegalArgumentException("Data ritiro non valida");
        }
        if (!data.eseguiValidazione(dati.dataConsegna())) {
            throw new IllegalArgumentException("Data consegna non valida");
        }
        if (!obbligatorio.eseguiValidazione(dati.fasciaOrariaRitiro())
            || !fasciaOraria.eseguiValidazione(dati.fasciaOrariaRitiro())) {
            throw new IllegalArgumentException("Fascia oraria ritiro non valida");
        }
        if (!obbligatorio.eseguiValidazione(dati.fasciaOrariaConsegna())
            || !fasciaOraria.eseguiValidazione(dati.fasciaOrariaConsegna())) {
            throw new IllegalArgumentException("Fascia oraria consegna non valida");
        }

        LocalDate oggi = LocalDate.now(clock);
        LocalDate ritiro = parseData(dati.dataRitiro());
        LocalDate consegna = parseData(dati.dataConsegna());
        if (ritiro.isBefore(oggi)) {
            throw new IllegalArgumentException("Data ritiro precedente alla data odierna");
        }
        if (consegna.isBefore(oggi) || consegna.isBefore(ritiro)) {
            throw new IllegalArgumentException("Data consegna non valida");
        }

        if (consegna.equals(ritiro)
            && inizioFascia(dati.fasciaOrariaConsegna()).isBefore(fineFascia(dati.fasciaOrariaRitiro()))) {
            throw new IllegalArgumentException("Fascia oraria consegna precedente al ritiro");
        }
    }

    private static ValidatoreCampo creaValidatore(ValidationStrategy strategia) {
        ValidatoreCampo validatore = new ValidatoreCampo();
        validatore.setStrategia(strategia);
        return validatore;
    }

    private LocalTime inizioFascia(String fascia) {
        return FasciaOrariaValidationStrategy.inizio(fascia);
    }

    private LocalTime fineFascia(String fascia) {
        return FasciaOrariaValidationStrategy.fine(fascia);
    }

    private LocalDate parseData(String valore) {
        return DataValidationStrategy.parseData(valore);
    }

    private UtenteAutenticato utenteAutenticato(Authentication authentication) {
        if (authentication == null
            || !(authentication.getPrincipal() instanceof UtenteAutenticato utente)
            || !authentication.isAuthenticated()) {
            return null;
        }
        return utente;
    }
}
