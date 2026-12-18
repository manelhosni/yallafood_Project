package com.yallafood.admindashboard.dto;

public record PlatAdminDto(
        String id,
        String categorieId,
        String nom,
        String description,
        double prix,
        String imageUrl,
        boolean disponible,
        int tempsPreparation,
        String allergenes) {
}
