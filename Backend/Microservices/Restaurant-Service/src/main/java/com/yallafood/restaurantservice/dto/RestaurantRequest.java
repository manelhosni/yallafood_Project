package com.yallafood.restaurantservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;

public record RestaurantRequest(
        @NotBlank(message = "Le nom est obligatoire.") @Size(min = 2, max = 150, message = "Le nom doit contenir entre 2 et 150 caractères.") String nom,
        @NotBlank(message = "L'adresse est obligatoire.") @Size(min = 5, max = 255, message = "L'adresse doit contenir entre 5 et 255 caractères.") String adresse,
        @Size(max = 30, message = "Le téléphone ne peut pas dépasser 30 caractères.")
        @Pattern(regexp = "^(?:|(?=.*[0-9])[0-9+(). -]{3,30})$", message = "Le téléphone doit contenir entre 3 et 30 caractères, dont un chiffre, et utiliser uniquement + ( ) . - et des espaces.") String telephone,
        @NotNull(message = "L'horaire d'ouverture est obligatoire.") LocalTime horaireOuverture,
        @NotNull(message = "L'horaire de fermeture est obligatoire.") LocalTime horaireFermeture,
        @NotNull(message = "Sélectionnez un restaurateur.") @Positive(message = "Le restaurateur sélectionné est invalide.") Integer idRestaurateur) {
}
