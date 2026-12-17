package com.yallafood.restaurantservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalTime;

@Entity
@Table(name = "restaurant")
public class Restaurant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_restaurant")
    private Integer id;

    @Column(nullable = false, length = 150)
    private String nom;

    @Column(nullable = false, length = 255)
    private String adresse;

    @Column(length = 30)
    private String telephone;

    @Column(name = "heure_ouverture")
    private LocalTime horaireOuverture;

    @Column(name = "heure_fermeture")
    private LocalTime horaireFermeture;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_restaurateur", nullable = false)
    private Restaurateur restaurateur;

    protected Restaurant() {
    }

    public Restaurant(
            String nom,
            String adresse,
            String telephone,
            LocalTime horaireOuverture,
            LocalTime horaireFermeture,
            Restaurateur restaurateur) {
        this.nom = nom;
        this.adresse = adresse;
        this.telephone = telephone;
        this.horaireOuverture = horaireOuverture;
        this.horaireFermeture = horaireFermeture;
        this.restaurateur = restaurateur;
    }

    public Integer getId() {
        return id;
    }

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

    public Restaurateur getRestaurateur() {
        return restaurateur;
    }

    public void setRestaurateur(Restaurateur restaurateur) {
        this.restaurateur = restaurateur;
    }
}
