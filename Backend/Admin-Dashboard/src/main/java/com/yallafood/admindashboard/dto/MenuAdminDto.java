package com.yallafood.admindashboard.dto;

import java.time.LocalDateTime;

public record MenuAdminDto(
        String id,
        Integer restaurantId,
        String nom,
        String description,
        String statut,
        LocalDateTime dateCreation,
        String imageUrl,
        int ordre) {

    public MenuAdminDto(
            String id,
            Integer restaurantId,
            String nom,
            String description,
            String statut,
            LocalDateTime dateCreation,
            String imageUrl) {
        this(id, restaurantId, nom, description, statut, dateCreation, imageUrl, 0);
    }

    public MenuAdminDto(
            String id,
            Integer restaurantId,
            String nom,
            String description,
            String statut,
            LocalDateTime dateCreation) {
        this(id, restaurantId, nom, description, statut, dateCreation, null, 0);
    }
}
