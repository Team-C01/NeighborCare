package it.unisa.neighborcare.model.entity;

public class Neighbor extends UtenteRegistrato {
    private String codiceNeighbor;
    private StatoNeighbor statoNeighbor;
    private String tipoDocumento;
    private String codiceDocumento;
    private byte[] immagineDocumento;
    private String motivoDisattivazione;
    private Integer idComunita;

    public String getCodiceNeighbor() { return codiceNeighbor; }
    public void setCodiceNeighbor(String codiceNeighbor) { this.codiceNeighbor = codiceNeighbor; }
    public StatoNeighbor getStatoNeighbor() { return statoNeighbor; }
    public void setStatoNeighbor(StatoNeighbor statoNeighbor) { this.statoNeighbor = statoNeighbor; }
    public String getTipoDocumento() { return tipoDocumento; }
    public void setTipoDocumento(String tipoDocumento) { this.tipoDocumento = tipoDocumento; }
    public String getCodiceDocumento() { return codiceDocumento; }
    public void setCodiceDocumento(String codiceDocumento) { this.codiceDocumento = codiceDocumento; }
    public byte[] getImmagineDocumento() { return immagineDocumento; }
    public void setImmagineDocumento(byte[] immagineDocumento) { this.immagineDocumento = immagineDocumento; }
    public String getMotivoDisattivazione() { return motivoDisattivazione; }
    public void setMotivoDisattivazione(String motivoDisattivazione) { this.motivoDisattivazione = motivoDisattivazione; }
    public Integer getIdComunita() { return idComunita; }
    public void setIdComunita(Integer idComunita) { this.idComunita = idComunita; }

    public boolean verifica() {
        if (statoNeighbor != StatoNeighbor.IN_ATTESA_DI_VERIFICA) {
            return false;
        }
        statoNeighbor = StatoNeighbor.VERIFICATO;
        return true;
    }

    public boolean rifiuta() {
        if (statoNeighbor != StatoNeighbor.IN_ATTESA_DI_VERIFICA) {
            return false;
        }
        statoNeighbor = StatoNeighbor.RIFIUTATO;
        return true;
    }
}
