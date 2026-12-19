package com.yallafood.admindashboard.dto;

import java.util.List;

public record PlatAdminDto(
        String id,
        String categorieId,
        String nom,
        String description,
        double prix,
        String imageUrl,
        boolean disponible,
        int tempsPreparation,
        String allergenes,
        String menuId,
        List<String> categorieIds) {

    public PlatAdminDto(
            String id,
            String categorieId,
            String nom,
            String description,
            double prix,
            String imageUrl,
            boolean disponible,
            int tempsPreparation,
            String allergenes) {
        this(
                id,
                categorieId,
                nom,
                description,
                prix,
                imageUrl,
                disponible,
                tempsPreparation,
                allergenes,
                null,
                categorieId == null ? List.of() : List.of(categorieId));
    }
}
