package it.unisa.neighborcare.model.entity;

public class Chat {
    private Integer idChat;
    private Integer idRichiesta;

    public Integer getIdChat() { return idChat; }
    public void setIdChat(Integer idChat) { this.idChat = idChat; }
    public Integer getIdRichiesta() { return idRichiesta; }
    public void setIdRichiesta(Integer idRichiesta) { this.idRichiesta = idRichiesta; }

    public boolean aggiungiMessaggio(Messaggio messaggio) {
        if (idChat == null || messaggio == null || messaggio.getTesto() == null
            || messaggio.getTesto().isBlank() || messaggio.getTesto().length() > 255) {
            return false;
        }
        messaggio.setIdChat(idChat);
        return true;
    }
}
