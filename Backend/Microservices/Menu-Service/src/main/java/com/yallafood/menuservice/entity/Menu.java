package com.yallafood.menuservice.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "menus")
public class Menu {

    @Id
    private String id;

    @Indexed
    private Integer restaurantId;

    private String nom;
    private String description;
    @Indexed
    private List<String> categorieIds = new ArrayList<>();
    private StatutMenu statut = StatutMenu.BROUILLON;
    private LocalDateTime dateCreation;

    public Menu() {
    }

    public Menu(Integer restaurantId, String nom, String description, StatutMenu statut) {
        this.restaurantId = restaurantId;
        this.nom = nom;
        this.description = description;
        this.statut = statut == null ? StatutMenu.BROUILLON : statut;
        this.dateCreation = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Integer getRestaurantId() {
        return restaurantId;
    }

    public void setRestaurantId(Integer restaurantId) {
        this.restaurantId = restaurantId;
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

    public List<String> getCategorieIds() {
        return categorieIds == null ? List.of() : categorieIds;
    }

    public void setCategorieIds(List<String> categorieIds) {
        this.categorieIds = categorieIds == null ? new ArrayList<>() : new ArrayList<>(categorieIds);
    }

    public StatutMenu getStatut() {
        return statut;
    }

    public void setStatut(StatutMenu statut) {
        this.statut = statut;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }
}
