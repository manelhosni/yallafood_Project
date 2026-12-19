package com.yallafood.menuservice.dto;

import com.yallafood.menuservice.entity.StatutMenu;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record MenuRequest(
        @NotNull(message = "L'identifiant du restaurant est obligatoire.")
        @Positive(message = "L'identifiant du restaurant doit être positif.")
        Integer restaurantId,
        @NotBlank(message = "Le nom du menu est obligatoire.")
        @Size(max = 150, message = "Le nom du menu ne peut pas dépasser 150 caractères.")
        String nom,
        @Size(max = 1000, message = "La description ne peut pas dépasser 1000 caractères.")
        String description,
        StatutMenu statut,
        @Size(max = 100, message = "Un menu ne peut pas contenir plus de 100 catégories.")
        List<String> categorieIds) {

    public MenuRequest(Integer restaurantId, String nom, String description, StatutMenu statut) {
        this(restaurantId, nom, description, statut, List.of());
    }
}
