package com.yallafood.commandeservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "lignes_commande")
public class LigneCommande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String platId;

    @Column(nullable = false)
    private int quantite;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal prix;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal sousTotal;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "commande_id", nullable = false)
    private Commande commande;

    protected LigneCommande() {
    }

    public LigneCommande(String platId, int quantite, BigDecimal prix, BigDecimal sousTotal) {
        this.platId = platId;
        this.quantite = quantite;
        this.prix = prix;
        this.sousTotal = sousTotal;
    }

    void setCommande(Commande commande) {
        this.commande = commande;
    }

    public Long getId() {
        return id;
    }

    public String getPlatId() {
        return platId;
    }

    public int getQuantite() {
        return quantite;
    }

    public BigDecimal getPrix() {
        return prix;
    }

    public BigDecimal getSousTotal() {
        return sousTotal;
    }
}
