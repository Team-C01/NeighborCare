package it.unisa.neighborcare.sottosistemi.gestione_richieste.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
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
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Set<String> TIPOLOGIE = Set.of(
        "Ritiro spesa",
        "Ritiro beni predisposti",
        "Piccola commissione personale",
        "Altro"
    );

    private final RichiestaDAO richiestaDAO;
    private final BeneficiarioDAO beneficiarioDAO;
    private final Clock clock;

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

        String dataCodice = dataRitiro.format(DateTimeFormatter.ofPattern("ddMMyyyy"));
        String prefisso = "REQ-" + dataCodice + "-";
        int numero = richiestaDAO.contaPerPrefissoCodice(prefisso) + 1;
        if (numero > 9999) {
            throw new IllegalStateException("Contatore richieste esaurito");
        }
        String codice = prefisso + String.format("%04d", numero);

        Richiesta richiesta = new Richiesta();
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
        ValidatoreCampo obbligatorio = new ValidatoreCampo();
        obbligatorio.setStrategia(new CampoObbligatorioStrategy());

        if (dati.tipologiaCommissione() == null
            || !TIPOLOGIE.contains(dati.tipologiaCommissione())) {
            throw new IllegalArgumentException("Tipologia commissione non valida");
        }
        if (!obbligatorio.eseguiValidazione(dati.descrizione())
            || dati.descrizione().trim().length() < 10
            || dati.descrizione().trim().length() > 1025) {
            throw new IllegalArgumentException("Descrizione non valida");
        }
        if (!indirizzoValido(dati.luogoRitiro())) {
            throw new IllegalArgumentException("Luogo di ritiro non valido");
        }
        if (!indirizzoValido(dati.luogoConsegna())) {
            throw new IllegalArgumentException("Luogo di consegna non valido");
        }

        LocalDate oggi = LocalDate.now(clock);
        LocalDate ritiro;
        LocalDate consegna;
        try {
            ritiro = parseData(dati.dataRitiro());
            consegna = parseData(dati.dataConsegna());
        } catch (DateTimeParseException errore) {
            throw new IllegalArgumentException("Formato data non valido");
        }
        if (ritiro.isBefore(oggi)) {
            throw new IllegalArgumentException("Data ritiro precedente alla data odierna");
        }
        if (consegna.isBefore(oggi) || consegna.isBefore(ritiro)) {
            throw new IllegalArgumentException("Data consegna non valida");
        }

        FasciaOrariaValidationStrategy fasce = new FasciaOrariaValidationStrategy();
        if (!fasce.valida(dati.fasciaOrariaRitiro())) {
            throw new IllegalArgumentException("Fascia oraria ritiro non valida");
        }
        if (!fasce.valida(dati.fasciaOrariaConsegna())) {
            throw new IllegalArgumentException("Fascia oraria consegna non valida");
        }
        if (consegna.equals(ritiro)
            && inizioFascia(dati.fasciaOrariaConsegna()).isBefore(fineFascia(dati.fasciaOrariaRitiro()))) {
            throw new IllegalArgumentException("Fascia oraria consegna precedente al ritiro");
        }
    }

    private boolean indirizzoValido(String indirizzo) {
        if (indirizzo == null || indirizzo.trim().length() < 1
            || indirizzo.trim().length() > 255) {
            return false;
        }
        String[] parti = indirizzo.split(",", -1);
        return parti.length == 2
            && parti[0].trim().matches(".+\\s+\\d+[a-zA-Z]?")
            && !parti[1].trim().isEmpty();
    }

    private LocalTime inizioFascia(String fascia) {
        return LocalTime.parse(fascia.split("\\s*-\\s*")[0]);
    }

    private LocalTime fineFascia(String fascia) {
        return LocalTime.parse(fascia.split("\\s*-\\s*")[1]);
    }

    private LocalDate parseData(String valore) {
        try {
            return LocalDate.parse(valore, DATA);
        } catch (DateTimeParseException ignorato) {
            return LocalDate.parse(valore);
        }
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
