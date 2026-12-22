package it.unisa.resolveIt.categoria.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class CategoriaDTO {
    private long ID_C;

    @NotBlank
    @Pattern(regexp = "^[A-ZÀ-ÿa-z\\s]{3,50}$")
    private String nome;

    private boolean stato;

    public CategoriaDTO() {
    }

    public CategoriaDTO(String nome, boolean stato) {
        this.nome = nome;
        this.stato = stato;
    }

    public long getID_C() {
        return ID_C;
    }

    public void setID_C(long ID_C) {
        this.ID_C = ID_C;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public boolean getStato() {
        return stato;
    }

    public void setStato(boolean stato) {
        this.stato = stato;
    }
}
