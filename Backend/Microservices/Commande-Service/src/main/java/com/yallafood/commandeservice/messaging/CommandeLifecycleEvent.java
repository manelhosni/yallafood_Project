package com.yallafood.commandeservice.messaging;

import com.yallafood.commandeservice.entity.StatutCommande;

public record CommandeLifecycleEvent(
        Long commandeId,
        String clientId,
        Integer restaurantId,
        StatutCommande statut) {
}
