package it.unisa.neighborcare.model.entity;

public class Beneficiario extends UtenteRegistrato {
    private String codiceBeneficiario;
    private Integer idComunita;

    public String getCodiceBeneficiario() { return codiceBeneficiario; }
    public void setCodiceBeneficiario(String codiceBeneficiario) { this.codiceBeneficiario = codiceBeneficiario; }
    public Integer getIdComunita() { return idComunita; }
    public void setIdComunita(Integer idComunita) { this.idComunita = idComunita; }
}
