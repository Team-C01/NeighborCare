package it.unisa.neighborcare.model.entity;

public record ComunitaConCoordinatore(
    Integer idComunita,
    String nome,
    String nomeCoordinatore,
    String cognomeCoordinatore
) {
}
