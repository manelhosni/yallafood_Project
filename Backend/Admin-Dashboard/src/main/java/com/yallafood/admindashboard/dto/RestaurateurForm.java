package com.yallafood.admindashboard.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

public class RestaurateurForm {

    @NotBlank(message = "Le nom est obligatoire.")
    @Size(min = 2, max = 100, message = "Le nom doit contenir entre 2 et 100 caractères.")
    @Pattern(regexp = "^[\\p{L}][\\p{L} '\\u2019-]*$", message = "Le nom ne peut contenir que des lettres, espaces, apostrophes et tirets.")
    private String nom;

    @NotBlank(message = "Le prénom est obligatoire.")
    @Size(min = 2, max = 100, message = "Le prénom doit contenir entre 2 et 100 caractères.")
    @Pattern(regexp = "^[\\p{L}][\\p{L} '\\u2019-]*$", message = "Le prénom ne peut contenir que des lettres, espaces, apostrophes et tirets.")
    private String prenom;

    @NotBlank(message = "L'adresse e-mail est obligatoire.")
    @Email(message = "Saisissez une adresse e-mail valide.")
    @Size(max = 255, message = "L'adresse e-mail ne peut pas dépasser 255 caractères.")
    private String email;

    @Size(max = 30, message = "Le téléphone ne peut pas dépasser 30 caractères.")
    @Pattern(regexp = "^(?:|(?=.*[0-9])[0-9+(). -]{3,30})$", message = "Le téléphone doit contenir entre 3 et 30 caractères, dont un chiffre, et utiliser uniquement + ( ) . - et des espaces.")
    private String telephone;

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }
}
