package it.unisa.neighborcare.model.entity;

import java.time.LocalDateTime;

public class Messaggio {
    private Integer idMessaggio;
    private String testo;
    private LocalDateTime dataOra;
    private Integer idChat;
    private Integer idMittente;

    public Integer getIdMessaggio() { return idMessaggio; }
    public void setIdMessaggio(Integer idMessaggio) { this.idMessaggio = idMessaggio; }
    public String getTesto() { return testo; }
    public void setTesto(String testo) { this.testo = testo; }
    public LocalDateTime getDataOra() { return dataOra; }
    public void setDataOra(LocalDateTime dataOra) { this.dataOra = dataOra; }
    public Integer getIdChat() { return idChat; }
    public void setIdChat(Integer idChat) { this.idChat = idChat; }
    public Integer getIdMittente() { return idMittente; }
    public void setIdMittente(Integer idMittente) { this.idMittente = idMittente; }
}
