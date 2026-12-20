package com.yallafood.menuservice.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.List;

@Document(collection = "plats")
@CompoundIndex(name = "dish_menu_order_idx", def = "{'menuId': 1, 'ordre': 1}")
public class Plat {

    @Id
    private String id;

    @Indexed
    private String menuId;

    // Kept to read dishes created before categories became reusable.
    private String categorieId;
    @Indexed
    private List<String> categorieIds = new ArrayList<>();

    private String nom;
    private String description;
    private double prix;
    private String imageUrl;
    private int ordre;
    private boolean disponible = true;
    private int tempsPreparation;
    private String allergenes;

    public Plat() {
    }

    public Plat(
            String categorieId,
            String nom,
            String description,
            double prix,
            String imageUrl,
            Boolean disponible,
            int tempsPreparation,
            String allergenes) {
        this.categorieId = categorieId;
        this.nom = nom;
        this.description = description;
        this.prix = prix;
        this.imageUrl = imageUrl;
        this.disponible = disponible == null || disponible;
        this.tempsPreparation = tempsPreparation;
        this.allergenes = allergenes;
    }

    public Plat(
            String menuId,
            List<String> categorieIds,
            String nom,
            String description,
            double prix,
            String imageUrl,
            Boolean disponible,
            int tempsPreparation,
            String allergenes) {
        this.menuId = menuId;
        setCategorieIds(categorieIds);
        this.nom = nom;
        this.description = description;
        this.prix = prix;
        this.imageUrl = imageUrl;
        this.disponible = disponible == null || disponible;
        this.tempsPreparation = tempsPreparation;
        this.allergenes = allergenes;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCategorieId() {
        return categorieId;
    }

    public void setCategorieId(String categorieId) {
        this.categorieId = categorieId;
    }

    public String getMenuId() {
        return menuId;
    }

    public void setMenuId(String menuId) {
        this.menuId = menuId;
    }

    public List<String> getCategorieIds() {
        if (categorieIds == null || categorieIds.isEmpty()) {
            return categorieId == null ? List.of() : List.of(categorieId);
        }
        return categorieIds;
    }

    public void setCategorieIds(List<String> categorieIds) {
        this.categorieIds = categorieIds == null ? new ArrayList<>() : new ArrayList<>(categorieIds);
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getPrix() {
        return prix;
    }

    public void setPrix(double prix) {
        this.prix = prix;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public int getOrdre() {
        return ordre;
    }

    public void setOrdre(int ordre) {
        this.ordre = ordre;
    }

    public boolean isDisponible() {
        return disponible;
    }

    public void setDisponible(boolean disponible) {
        this.disponible = disponible;
    }

    public int getTempsPreparation() {
        return tempsPreparation;
    }

    public void setTempsPreparation(int tempsPreparation) {
        this.tempsPreparation = tempsPreparation;
    }

    public String getAllergenes() {
        return allergenes;
    }

    public void setAllergenes(String allergenes) {
        this.allergenes = allergenes;
    }
}
