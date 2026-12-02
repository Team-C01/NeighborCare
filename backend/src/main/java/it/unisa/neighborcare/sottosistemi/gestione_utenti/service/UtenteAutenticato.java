package it.unisa.neighborcare.sottosistemi.gestione_utenti.service;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public final class UtenteAutenticato implements UserDetails {
    private final Integer idUtente;
    private final String nome;
    private final String cognome;
    private final String email;
    private final String passwordHash;
    private final String ruolo;
    private final Integer idComunita;
    private final boolean abilitato;

    public UtenteAutenticato(
        Integer idUtente,
        String nome,
        String cognome,
        String email,
        String passwordHash,
        String ruolo,
        Integer idComunita,
        boolean abilitato
    ) {
        this.idUtente = idUtente;
        this.nome = nome;
        this.cognome = cognome;
        this.email = email;
        this.passwordHash = passwordHash;
        this.ruolo = ruolo;
        this.idComunita = idComunita;
        this.abilitato = abilitato;
    }

    public Integer getIdUtente() {
        return idUtente;
    }

    public String getNome() {
        return nome;
    }

    public String getCognome() {
        return cognome;
    }

    public String getEmail() {
        return email;
    }

    public String getRuolo() {
        return ruolo;
    }

    public Integer getIdComunita() {
        return idComunita;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + ruolo));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isEnabled() {
        return abilitato;
    }
}
