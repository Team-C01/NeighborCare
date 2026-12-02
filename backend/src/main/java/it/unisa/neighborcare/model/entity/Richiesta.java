package it.unisa.neighborcare.model.entity;

import java.time.LocalDateTime;

public class Richiesta {
    private Integer idRichiesta;
    private String codiceRichiesta;
    private String tipologiaCommissione;
    private String descrizione;
    private LocalDateTime inizioFasciaConsegna;
    private LocalDateTime fineFasciaConsegna;
    private LocalDateTime inizioFasciaRitiro;
    private LocalDateTime fineFasciaRitiro;
    private String luogoRitiro;
    private String luogoConsegna;
    private LocalDateTime dataRitiro;
    private LocalDateTime dataConsegna;
    private LocalDateTime dataCompletamento;
    private LocalDateTime dataCreazione;
    private StatoRichiesta stato;
    private Integer idComunita;
    private Integer idBeneficiario;
    private Integer idNeighbor;

    public Integer getIdRichiesta() { return idRichiesta; }
    public void setIdRichiesta(Integer idRichiesta) { this.idRichiesta = idRichiesta; }
    public String getCodiceRichiesta() { return codiceRichiesta; }
    public void setCodiceRichiesta(String codiceRichiesta) { this.codiceRichiesta = codiceRichiesta; }
    public String getTipologiaCommissione() { return tipologiaCommissione; }
    public void setTipologiaCommissione(String tipologiaCommissione) { this.tipologiaCommissione = tipologiaCommissione; }
    public String getDescrizione() { return descrizione; }
    public void setDescrizione(String descrizione) { this.descrizione = descrizione; }
    public LocalDateTime getInizioFasciaConsegna() { return inizioFasciaConsegna; }
    public void setInizioFasciaConsegna(LocalDateTime inizioFasciaConsegna) { this.inizioFasciaConsegna = inizioFasciaConsegna; }
    public LocalDateTime getFineFasciaConsegna() { return fineFasciaConsegna; }
    public void setFineFasciaConsegna(LocalDateTime fineFasciaConsegna) { this.fineFasciaConsegna = fineFasciaConsegna; }
    public LocalDateTime getInizioFasciaRitiro() { return inizioFasciaRitiro; }
    public void setInizioFasciaRitiro(LocalDateTime inizioFasciaRitiro) { this.inizioFasciaRitiro = inizioFasciaRitiro; }
    public LocalDateTime getFineFasciaRitiro() { return fineFasciaRitiro; }
    public void setFineFasciaRitiro(LocalDateTime fineFasciaRitiro) { this.fineFasciaRitiro = fineFasciaRitiro; }
    public String getLuogoRitiro() { return luogoRitiro; }
    public void setLuogoRitiro(String luogoRitiro) { this.luogoRitiro = luogoRitiro; }
    public String getLuogoConsegna() { return luogoConsegna; }
    public void setLuogoConsegna(String luogoConsegna) { this.luogoConsegna = luogoConsegna; }
    public LocalDateTime getDataRitiro() { return dataRitiro; }
    public void setDataRitiro(LocalDateTime dataRitiro) { this.dataRitiro = dataRitiro; }
    public LocalDateTime getDataConsegna() { return dataConsegna; }
    public void setDataConsegna(LocalDateTime dataConsegna) { this.dataConsegna = dataConsegna; }
    public LocalDateTime getDataCompletamento() { return dataCompletamento; }
    public void setDataCompletamento(LocalDateTime dataCompletamento) { this.dataCompletamento = dataCompletamento; }
    public LocalDateTime getDataCreazione() { return dataCreazione; }
    public void setDataCreazione(LocalDateTime dataCreazione) { this.dataCreazione = dataCreazione; }
    public StatoRichiesta getStato() { return stato; }
    public void setStato(StatoRichiesta stato) { this.stato = stato; }
    public Integer getIdComunita() { return idComunita; }
    public void setIdComunita(Integer idComunita) { this.idComunita = idComunita; }
    public Integer getIdBeneficiario() { return idBeneficiario; }
    public void setIdBeneficiario(Integer idBeneficiario) { this.idBeneficiario = idBeneficiario; }
    public Integer getIdNeighbor() { return idNeighbor; }
    public void setIdNeighbor(Integer idNeighbor) { this.idNeighbor = idNeighbor; }
}
