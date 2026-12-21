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
        List<String> categorieIds,
        int ordre) {

    public PlatAdminDto(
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
        this(id, categorieId, nom, description, prix, imageUrl, disponible, tempsPreparation,
                allergenes, menuId, categorieIds, 0);
    }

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
                categorieId == null ? List.of() : List.of(categorieId),
                0);
    }
}
