package it.unisa.neighborcare.sottosistemi.gestione_utenti.service;

import java.time.LocalDate;
import java.util.Locale;
import java.util.regex.Pattern;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.neighborcare.model.dao.BeneficiarioDAO;
import it.unisa.neighborcare.model.dao.ComunitaDAO;
import it.unisa.neighborcare.model.dao.UtenteRegistratoDAO;
import it.unisa.neighborcare.model.entity.Beneficiario;
import it.unisa.neighborcare.model.entity.UtenteRegistrato;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.controller.RegistrazioneBeneficiarioDTO;

@Service
public class RegistrazioneService {
    private static final Pattern NOME_VALIDO = Pattern.compile("^[a-zA-ZÀ-ÖØ-öø-ÿ' -]{2,50}$");
    private static final Pattern INDIRIZZO_VALIDO = Pattern.compile("^[a-zA-Z0-9/' ,\\-]{4,100}$");
    private static final Pattern EMAIL_CARATTERI_VALIDI = Pattern.compile("^[a-zA-Z0-9._+@-]{6,100}$");
    private static final Pattern PASSWORD_VALIDO = Pattern.compile(
        "^[a-zA-Z0-9 !\"#$%&'()*+,\\-./:;<=>?@\\[\\\\\\]^_`{|}~]{8,60}$"
    );
    private static final LocalDate DATA_MINIMA = LocalDate.of(1900, 1, 1);
    private final UtenteRegistratoDAO utenteRegistratoDAO;
    private final BeneficiarioDAO beneficiarioDAO;
    private final ComunitaDAO comunitaDAO;
    private final PasswordEncoder passwordEncoder;

    public RegistrazioneService(
        UtenteRegistratoDAO utenteRegistratoDAO,
        BeneficiarioDAO beneficiarioDAO,
        ComunitaDAO comunitaDAO,
        PasswordEncoder passwordEncoder
    ) {
        this.utenteRegistratoDAO = utenteRegistratoDAO;
        this.beneficiarioDAO = beneficiarioDAO;
        this.comunitaDAO = comunitaDAO;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Beneficiario registra(RegistrazioneBeneficiarioDTO dati) {
        UtenteRegistrato utente = preparaUtente(dati);
        Beneficiario beneficiario = creaBeneficiario(dati, utente);

        try {
            int idUtente = utenteRegistratoDAO.inserisci(beneficiario);
            beneficiario.setCodiceBeneficiario(
                String.format(Locale.ROOT, "BN%04d", idUtente)
            );
            beneficiarioDAO.inserisciConUtenteEsistente(beneficiario);
        } catch (DuplicateKeyException errore) {
            throw emailDuplicata(errore);
        }
        return beneficiario;
    }

    @Transactional
    public UtenteRegistrato creaUtenteRegistrato(RegistrazioneBeneficiarioDTO dati) {
        UtenteRegistrato utente = preparaUtente(dati);
        try {
            utenteRegistratoDAO.inserisci(utente);
        } catch (DuplicateKeyException errore) {
            throw emailDuplicata(errore);
        }
        return utente;
    }

    private UtenteRegistrato preparaUtente(RegistrazioneBeneficiarioDTO dati) {
        valida(dati);
        if (!comunitaDAO.esisteConCoordinatore(dati.idComunita())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Seleziona una comunità esistente con un Coordinatore"
            );
        }
        if (utenteRegistratoDAO.trovaPerEmail(dati.email()).isPresent()) {
            throw emailDuplicata(null);
        }

        UtenteRegistrato utente = new UtenteRegistrato();
        utente.setNome(dati.nome());
        utente.setCognome(dati.cognome());
        utente.setDataNascita(dati.dataNascita());
        utente.setIndirizzo(dati.indirizzo());
        utente.setEmail(dati.email().toLowerCase(Locale.ROOT));
        utente.setPasswordHash(passwordEncoder.encode(dati.password()));
        return utente;
    }

    private Beneficiario creaBeneficiario(RegistrazioneBeneficiarioDTO dati, UtenteRegistrato utente) {
        Beneficiario beneficiario = new Beneficiario();
        beneficiario.setNome(utente.getNome());
        beneficiario.setCognome(utente.getCognome());
        beneficiario.setDataNascita(utente.getDataNascita());
        beneficiario.setIndirizzo(utente.getIndirizzo());
        beneficiario.setEmail(utente.getEmail());
        beneficiario.setPasswordHash(utente.getPasswordHash());
        beneficiario.setIdComunita(dati.idComunita());
        return beneficiario;
    }

    private ResponseStatusException emailDuplicata(Throwable errore) {
        return new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Questo indirizzo email è già registrato.",
            errore
        );
    }

    private void valida(RegistrazioneBeneficiarioDTO dati) {
        if (dati == null) {
            throw nonValido("I dati di registrazione sono obbligatori");
        }
        validaTesto(dati.nome(), "Il nome", 2, 50, NOME_VALIDO);
        validaTesto(dati.cognome(), "Il cognome", 2, 50, NOME_VALIDO);
        if (dati.dataNascita() == null
            || dati.dataNascita().isBefore(DATA_MINIMA)
            || dati.dataNascita().isAfter(LocalDate.now().minusYears(18))) {
            throw nonValido(
                "La data di nascita deve essere compresa tra il 01/01/1900 "
                    + "e almeno 18 anni prima di oggi"
            );
        }
        validaTesto(dati.indirizzo(), "L'indirizzo", 4, 100, INDIRIZZO_VALIDO);
        validaTesto(dati.email(), "L'email", 6, 100, EMAIL_CARATTERI_VALIDI);
        if (!emailValida(dati.email())) {
            throw nonValido("Inserisci un indirizzo email valido");
        }
        validaTesto(dati.password(), "La password", 8, 60, PASSWORD_VALIDO);
        if (dati.idComunita() == null || dati.idComunita() <= 0) {
            throw nonValido("La comunità è obbligatoria");
        }
    }

    private boolean emailValida(String email) {
        int separatore = email.indexOf('@');
        if (separatore <= 0
            || separatore != email.lastIndexOf('@')
            || separatore == email.length() - 1) {
            return false;
        }

        String parteLocale = email.substring(0, separatore);
        if (!parteLocaleValida(parteLocale)) {
            return false;
        }

        String[] etichetteDominio = email.substring(separatore + 1).split("\\.", -1);
        if (etichetteDominio.length < 2) {
            return false;
        }
        for (int i = 0; i < etichetteDominio.length - 1; i++) {
            if (!etichettaDominioValida(etichetteDominio[i])) {
                return false;
            }
        }
        return estensioneValida(etichetteDominio[etichetteDominio.length - 1]);
    }

    private boolean parteLocaleValida(String parteLocale) {
        if (!carattereAlfanumericoAscii(parteLocale.charAt(0))
            || !carattereAlfanumericoAscii(parteLocale.charAt(parteLocale.length() - 1))) {
            return false;
        }
        for (int i = 0; i < parteLocale.length(); i++) {
            char carattere = parteLocale.charAt(i);
            if (carattereAlfanumericoAscii(carattere)) {
                continue;
            }
            if ((carattere != '.' && carattere != '_' && carattere != '+' && carattere != '-')
                || i == 0
                || i == parteLocale.length() - 1
                || !carattereAlfanumericoAscii(parteLocale.charAt(i - 1))
                || !carattereAlfanumericoAscii(parteLocale.charAt(i + 1))) {
                return false;
            }
        }
        return true;
    }

    private boolean etichettaDominioValida(String etichetta) {
        if (etichetta.isEmpty()
            || !carattereAlfanumericoAscii(etichetta.charAt(0))
            || !carattereAlfanumericoAscii(etichetta.charAt(etichetta.length() - 1))) {
            return false;
        }
        for (int i = 0; i < etichetta.length(); i++) {
            char carattere = etichetta.charAt(i);
            if (!carattereAlfanumericoAscii(carattere) && carattere != '-') {
                return false;
            }
        }
        return true;
    }

    private boolean estensioneValida(String estensione) {
        if (estensione.length() < 2) {
            return false;
        }
        for (int i = 0; i < estensione.length(); i++) {
            char carattere = estensione.charAt(i);
            if ((carattere < 'A' || carattere > 'Z')
                && (carattere < 'a' || carattere > 'z')) {
                return false;
            }
        }
        return true;
    }

    private boolean carattereAlfanumericoAscii(char carattere) {
        return (carattere >= 'A' && carattere <= 'Z')
            || (carattere >= 'a' && carattere <= 'z')
            || (carattere >= '0' && carattere <= '9');
    }

    private void validaTesto(
        String valore,
        String campo,
        int minimo,
        int massimo,
        Pattern formato
    ) {
        if (valore == null) {
            throw nonValido(campo + " è obbligatorio.");
        }
        if (valore.length() < minimo || valore.length() > massimo) {
            throw nonValido(campo + " deve contenere da " + minimo + " a " + massimo + " caratteri.");
        }
        if (!formato.matcher(valore).matches()) {
            throw nonValido(campo + " contiene caratteri non consentiti.");
        }
    }

    private ResponseStatusException nonValido(String messaggio) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, messaggio);
    }
}
