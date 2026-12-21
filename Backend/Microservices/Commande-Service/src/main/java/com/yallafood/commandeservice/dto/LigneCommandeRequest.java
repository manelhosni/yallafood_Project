package com.yallafood.commandeservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record LigneCommandeRequest(
        @NotBlank @Size(max = 100) String platId,
        @Positive int quantite) {
}
