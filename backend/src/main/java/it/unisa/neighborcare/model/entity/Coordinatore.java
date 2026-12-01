package it.unisa.neighborcare.model.entity;

public class Coordinatore extends UtenteRegistrato {
    private Integer codiceCoordinatore;
    private Integer idComunita;

    public Integer getCodiceCoordinatore() { return codiceCoordinatore; }
    public void setCodiceCoordinatore(Integer codiceCoordinatore) { this.codiceCoordinatore = codiceCoordinatore; }
    public Integer getIdComunita() { return idComunita; }
    public void setIdComunita(Integer idComunita) { this.idComunita = idComunita; }
}
