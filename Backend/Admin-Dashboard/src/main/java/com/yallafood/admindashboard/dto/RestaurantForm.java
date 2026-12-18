package com.yallafood.admindashboard.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalTime;

public class RestaurantForm {

    @NotBlank(message = "Le nom est obligatoire.")
    @Size(min = 2, max = 150, message = "Le nom doit contenir entre 2 et 150 caractères.")
    private String nom;

    @NotBlank(message = "L'adresse est obligatoire.")
    @Size(min = 5, max = 255, message = "L'adresse doit contenir entre 5 et 255 caractères.")
    private String adresse;

    @Size(max = 30, message = "Le téléphone ne peut pas dépasser 30 caractères.")
    @Pattern(regexp = "^(?:|(?=.*[0-9])[0-9+(). -]{3,30})$", message = "Le téléphone doit contenir entre 3 et 30 caractères, dont un chiffre, et utiliser uniquement + ( ) . - et des espaces.")
    private String telephone;

    @NotNull(message = "L'horaire d'ouverture est obligatoire.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime horaireOuverture;

    @NotNull(message = "L'horaire de fermeture est obligatoire.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime horaireFermeture;

    @NotNull(message = "Sélectionnez un restaurateur.")
    @Positive(message = "Le restaurateur sélectionné est invalide.")
    private Integer idRestaurateur;

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getAdresse() {
        return adresse;
    }

    public void setAdresse(String adresse) {
        this.adresse = adresse;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    public Integer getIdRestaurateur() {
        return idRestaurateur;
    }

    public void setIdRestaurateur(Integer idRestaurateur) {
        this.idRestaurateur = idRestaurateur;
    }

    public LocalTime getHoraireOuverture() {
        return horaireOuverture;
    }

    public void setHoraireOuverture(LocalTime horaireOuverture) {
        this.horaireOuverture = horaireOuverture;
    }

    public LocalTime getHoraireFermeture() {
        return horaireFermeture;
    }

    public void setHoraireFermeture(LocalTime horaireFermeture) {
        this.horaireFermeture = horaireFermeture;
    }

    public static RestaurantForm from(RestaurantSummary restaurant) {
        RestaurantForm form = new RestaurantForm();
        form.setNom(restaurant.nom());
        form.setAdresse(restaurant.adresse());
        form.setTelephone(restaurant.telephone());
        form.setHoraireOuverture(restaurant.horaireOuverture());
        form.setHoraireFermeture(restaurant.horaireFermeture());
        form.setIdRestaurateur(restaurant.idRestaurateur());
        return form;
    }
}
