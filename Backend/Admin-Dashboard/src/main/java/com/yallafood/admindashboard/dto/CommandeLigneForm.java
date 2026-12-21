package com.yallafood.admindashboard.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public class CommandeLigneForm {

    @NotBlank(message = "Choisissez un plat.")
    @Size(max = 100)
    private String platId;

    @Positive(message = "La quantité doit être supérieure à zéro.")
    private int quantite = 1;

    public String getPlatId() {
        return platId;
    }

    public void setPlatId(String platId) {
        this.platId = platId;
    }

    public int getQuantite() {
        return quantite;
    }

    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }
}
