package com.yallafood.admindashboard.dto;

import java.time.LocalDateTime;
import java.util.List;

public record MenuAdminDto(
        String id,
        Integer restaurantId,
        String nom,
        String description,
        String statut,
        LocalDateTime dateCreation,
        List<String> categorieIds) {

    public MenuAdminDto(
            String id,
            Integer restaurantId,
            String nom,
            String description,
            String statut,
            LocalDateTime dateCreation) {
        this(id, restaurantId, nom, description, statut, dateCreation, List.of());
    }
}
