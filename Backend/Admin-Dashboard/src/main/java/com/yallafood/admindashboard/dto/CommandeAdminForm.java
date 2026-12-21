package com.yallafood.admindashboard.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

public class CommandeAdminForm {

    @NotBlank(message = "L'identifiant du client est obligatoire.")
    @Size(max = 100, message = "L'identifiant du client ne peut pas dépasser 100 caractères.")
    private String clientId;

    @NotNull(message = "Choisissez un restaurant.")
    @Positive(message = "Le restaurant sélectionné est invalide.")
    private Integer restaurantId;

    @NotBlank(message = "Choisissez un mode de commande.")
    @Pattern(regexp = "LIVRAISON|A_EMPORTER", message = "Le mode de commande est invalide.")
    private String mode = "LIVRAISON";

    @NotBlank(message = "L'adresse de livraison est obligatoire.")
    @Size(max = 500, message = "L'adresse ne peut pas dépasser 500 caractères.")
    private String adresseLivraison;

    @NotEmpty(message = "Ajoutez au moins un plat à la commande.")
    @Valid
    private List<CommandeLigneForm> lignesCommande =
            new ArrayList<>(List.of(new CommandeLigneForm()));

    private String statut;

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public Integer getRestaurantId() {
        return restaurantId;
    }

    public void setRestaurantId(Integer restaurantId) {
        this.restaurantId = restaurantId;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public String getAdresseLivraison() {
        return adresseLivraison;
    }

    public void setAdresseLivraison(String adresseLivraison) {
        this.adresseLivraison = adresseLivraison;
    }

    public List<CommandeLigneForm> getLignesCommande() {
        return lignesCommande;
    }

    public void setLignesCommande(List<CommandeLigneForm> lignesCommande) {
        this.lignesCommande = lignesCommande;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }

    public static CommandeAdminForm from(CommandeAdminDto order) {
        CommandeAdminForm form = new CommandeAdminForm();
        form.setClientId(order.clientId());
        form.setRestaurantId(order.restaurantId());
        form.setMode(order.mode());
        form.setAdresseLivraison(order.adresseLivraison());
        form.setStatut(order.statut());
        form.setLignesCommande(order.lignesCommande().stream()
                .map(line -> {
                    CommandeLigneForm formLine = new CommandeLigneForm();
                    formLine.setPlatId(line.platId());
                    formLine.setQuantite(line.quantite());
                    return formLine;
                })
                .toList());
        return form;
    }
}
