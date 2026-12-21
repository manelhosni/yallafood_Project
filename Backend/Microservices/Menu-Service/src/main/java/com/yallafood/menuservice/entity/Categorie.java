package com.yallafood.menuservice.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "categories")
public class Categorie {

    @Id
    private String id;

    // Kept to read categories created before categories became reusable.
    private String menuId;

    private String nom;
    private int ordre;

    public Categorie() {
    }

    public Categorie(String nom, int ordre) {
        this.nom = nom;
        this.ordre = ordre;
    }

    public Categorie(String menuId, String nom, int ordre) {
        this.menuId = menuId;
        this.nom = nom;
        this.ordre = ordre;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getMenuId() {
        return menuId;
    }

    public void setMenuId(String menuId) {
        this.menuId = menuId;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public int getOrdre() {
        return ordre;
    }

    public void setOrdre(int ordre) {
        this.ordre = ordre;
    }
}
