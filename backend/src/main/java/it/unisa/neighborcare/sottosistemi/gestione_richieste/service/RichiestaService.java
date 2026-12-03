package it.unisa.neighborcare.sottosistemi.gestione_richieste.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import it.unisa.neighborcare.model.dao.BeneficiarioDAO;
import it.unisa.neighborcare.model.dao.RichiestaDAO;
import it.unisa.neighborcare.model.entity.Richiesta;
import it.unisa.neighborcare.model.entity.StatoRichiesta;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.controller.DatiRichiestaDTO;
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
    private final Clock clock;
    private final ValidatoreCampo obbligatorio = creaValidatore(new CampoObbligatorioStrategy());
    private final ValidatoreCampo descrizione = creaValidatore(new DescrizioneValidationStrategy());
    private final ValidatoreCampo indirizzo = creaValidatore(new IndirizzoValidationStrategy());
    private final ValidatoreCampo data = creaValidatore(new DataValidationStrategy());
    private final ValidatoreCampo fasciaOraria = creaValidatore(new FasciaOrariaValidationStrategy());

    @Autowired
    public RichiestaService(RichiestaDAO richiestaDAO, BeneficiarioDAO beneficiarioDAO) {
        this(richiestaDAO, beneficiarioDAO, Clock.systemDefaultZone());
    }

    RichiestaService(RichiestaDAO richiestaDAO, BeneficiarioDAO beneficiarioDAO, Clock clock) {
        this.richiestaDAO = richiestaDAO;
        this.beneficiarioDAO = beneficiarioDAO;
        this.clock = clock;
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

    public List<Richiesta> ottieniRichiesteBeneficiario(Authentication authentication) {
        UtenteAutenticato utente = utenteAutenticato(authentication);
        if (utente == null || !RuoloUtente.BENEFICIARIO.equals(utente.getRuolo())) {
            throw new SecurityException("Solo un Beneficiario può consultare le proprie richieste");
        }
        return richiestaDAO.trovaPerBeneficiario(utente.getIdUtente());
    }

    public List<Richiesta> ottieniRichiesteInAttesaDellaComunita(Authentication authentication) {
        UtenteAutenticato utente = utenteAutenticato(authentication);
        if (utente == null
            || !(RuoloUtente.NEIGHBOR.equals(utente.getRuolo())
                || RuoloUtente.COORDINATORE.equals(utente.getRuolo()))) {
            throw new SecurityException("Ruolo non autorizzato");
        }
        return richiestaDAO.trovaInAttesaPerComunita(utente.getIdComunita());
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
