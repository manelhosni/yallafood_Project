package com.yallafood.menuservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CategorieRequest(
        @NotBlank(message = "Le nom de la catégorie est obligatoire.")
        @Size(max = 100, message = "Le nom de la catégorie ne peut pas dépasser 100 caractères.")
        String nom,
        @PositiveOrZero(message = "L'ordre doit être supérieur ou égal à zéro.")
        int ordre) {
}
