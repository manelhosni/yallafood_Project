package com.yallafood.commandeservice.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "commandes")
public class Commande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String clientId;

    @Column(nullable = false)
    private Integer restaurantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ModeCommande mode;

    @Column(length = 500)
    private String adresseLivraison;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal fraisLivraison;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal montantTotal;

    @Column(nullable = false)
    private Instant dateCommande;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatutCommande statut;

    @Version
    private Long version;

    @Column(name = "idempotency_key", unique = true, length = 36)
    private String idempotencyKey;

    @OneToMany(mappedBy = "commande", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<LigneCommande> lignesCommande = new ArrayList<>();

    protected Commande() {
    }

    public Commande(
            String clientId,
            Integer restaurantId,
            ModeCommande mode,
            String adresseLivraison,
            BigDecimal fraisLivraison,
            BigDecimal montantTotal,
            Instant dateCommande,
            StatutCommande statut) {
        this.clientId = clientId;
        this.restaurantId = restaurantId;
        this.mode = mode;
        this.adresseLivraison = adresseLivraison;
        this.fraisLivraison = fraisLivraison;
        this.montantTotal = montantTotal;
        this.dateCommande = dateCommande;
        this.statut = statut;
    }

    public void ajouterLigne(LigneCommande ligne) {
        lignesCommande.add(ligne);
        ligne.setCommande(this);
    }

    public void viderLignes() {
        lignesCommande.clear();
    }

    public Long getId() {
        return id;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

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

    public ModeCommande getMode() {
        return mode;
    }

    public void setMode(ModeCommande mode) {
        this.mode = mode;
    }

    public String getAdresseLivraison() {
        return adresseLivraison;
    }

    public void setAdresseLivraison(String adresseLivraison) {
        this.adresseLivraison = adresseLivraison;
    }

    public BigDecimal getFraisLivraison() {
        return fraisLivraison;
    }

    public void setFraisLivraison(BigDecimal fraisLivraison) {
        this.fraisLivraison = fraisLivraison;
    }

    public BigDecimal getMontantTotal() {
        return montantTotal;
    }

    public void setMontantTotal(BigDecimal montantTotal) {
        this.montantTotal = montantTotal;
    }

    public Instant getDateCommande() {
        return dateCommande;
    }

    public StatutCommande getStatut() {
        return statut;
    }

    public void setStatut(StatutCommande statut) {
        this.statut = statut;
    }

    public List<LigneCommande> getLignesCommande() {
        return lignesCommande;
    }
}
