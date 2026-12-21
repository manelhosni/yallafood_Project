package com.yallafood.commandeservice.dto;

import com.yallafood.commandeservice.entity.ModeCommande;
import com.yallafood.commandeservice.entity.StatutCommande;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CommandeResponse(
        Long id,
        String clientId,
        Integer restaurantId,
        ModeCommande mode,
        String adresseLivraison,
        BigDecimal fraisLivraison,
        List<LigneCommandeResponse> lignesCommande,
        BigDecimal montantTotal,
        Instant dateCommande,
        StatutCommande statut) {
}
