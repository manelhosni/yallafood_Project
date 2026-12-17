package com.yallafood.restaurantservice.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RestaurateurRequest(
        @NotBlank(message = "Le nom est obligatoire.") @Size(min = 2, max = 100, message = "Le nom doit contenir entre 2 et 100 caractères.")
        @Pattern(regexp = "^[\\p{L}][\\p{L} '\\u2019-]*$", message = "Le nom ne peut contenir que des lettres, espaces, apostrophes et tirets.") String nom,
        @NotBlank(message = "Le prénom est obligatoire.") @Size(min = 2, max = 100, message = "Le prénom doit contenir entre 2 et 100 caractères.")
        @Pattern(regexp = "^[\\p{L}][\\p{L} '\\u2019-]*$", message = "Le prénom ne peut contenir que des lettres, espaces, apostrophes et tirets.") String prenom,
        @NotBlank(message = "L'adresse e-mail est obligatoire.") @Email(message = "Saisissez une adresse e-mail valide.")
        @Size(max = 255, message = "L'adresse e-mail ne peut pas dépasser 255 caractères.") String email,
        @Size(max = 30, message = "Le téléphone ne peut pas dépasser 30 caractères.")
        @Pattern(regexp = "^(?:|(?=.*[0-9])[0-9+(). -]{3,30})$", message = "Le téléphone doit contenir entre 3 et 30 caractères, dont un chiffre, et utiliser uniquement + ( ) . - et des espaces.") String telephone) {
}
