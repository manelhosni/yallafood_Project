package com.yallafood.menuservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.List;

public record PlatRequest(
        @NotBlank(message = "Le nom du plat est obligatoire.")
        @Size(max = 150, message = "Le nom du plat ne peut pas dépasser 150 caractères.")
        String nom,
        @Size(max = 1000, message = "La description ne peut pas dépasser 1000 caractères.")
        String description,
        @Positive(message = "Le prix doit être supérieur à zéro.")
        double prix,
        @Size(max = 2048, message = "L'URL de l'image ne peut pas dépasser 2048 caractères.")
        String imageUrl,
        Boolean disponible,
        @PositiveOrZero(message = "Le temps de préparation doit être supérieur ou égal à zéro.")
        int tempsPreparation,
        @Size(max = 500, message = "La liste des allergènes ne peut pas dépasser 500 caractères.")
        String allergenes,
        @Size(max = 50, message = "Un plat ne peut pas contenir plus de 50 catégories.")
        List<String> categorieIds,
        @jakarta.validation.constraints.PositiveOrZero(message = "L'ordre doit être supérieur ou égal à zéro.")
        Integer ordre) {

    public PlatRequest(
            String nom,
            String description,
            double prix,
            String imageUrl,
            Boolean disponible,
            int tempsPreparation,
            String allergenes,
            List<String> categorieIds) {
        this(nom, description, prix, imageUrl, disponible, tempsPreparation, allergenes, categorieIds, null);
    }

    public PlatRequest(
            String nom,
            String description,
            double prix,
            String imageUrl,
            Boolean disponible,
            int tempsPreparation,
            String allergenes) {
        this(nom, description, prix, imageUrl, disponible, tempsPreparation, allergenes, null, null);
    }
}
