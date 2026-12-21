package com.yallafood.commandeservice.dto;

import java.util.List;

public record PlatResponse(
        String id,
        String menuId,
        String categorieId,
        List<String> categorieIds,
        String nom,
        String description,
        double prix,
        String imageUrl,
        int ordre,
        boolean disponible,
        int tempsPreparation,
        String allergenes) {
}
