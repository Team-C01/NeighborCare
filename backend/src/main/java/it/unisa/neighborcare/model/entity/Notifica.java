package it.unisa.neighborcare.model.entity;

import java.time.LocalDateTime;

public class Notifica {
    private Integer idNotifica;
    private String codiceNotifica;
    private String titolo;
    private String testo;
    private TipoNotifica tipoNotifica;
    private LocalDateTime dataOra;
    private Integer idDestinatario;

    public Integer getIdNotifica() { return idNotifica; }
    public void setIdNotifica(Integer idNotifica) { this.idNotifica = idNotifica; }
    public String getCodiceNotifica() { return codiceNotifica; }
    public void setCodiceNotifica(String codiceNotifica) { this.codiceNotifica = codiceNotifica; }
    public String getTitolo() { return titolo; }
    public void setTitolo(String titolo) { this.titolo = titolo; }
    public String getTesto() { return testo; }
    public void setTesto(String testo) { this.testo = testo; }
    public TipoNotifica getTipoNotifica() { return tipoNotifica; }
    public void setTipoNotifica(TipoNotifica tipoNotifica) { this.tipoNotifica = tipoNotifica; }
    public LocalDateTime getDataOra() { return dataOra; }
    public void setDataOra(LocalDateTime dataOra) { this.dataOra = dataOra; }
    public Integer getIdDestinatario() { return idDestinatario; }
    public void setIdDestinatario(Integer idDestinatario) { this.idDestinatario = idDestinatario; }
}
