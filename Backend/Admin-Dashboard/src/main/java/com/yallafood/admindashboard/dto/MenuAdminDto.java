package com.yallafood.admindashboard.dto;

import java.time.LocalDateTime;

public record MenuAdminDto(
        String id,
        Integer restaurantId,
        String nom,
        String description,
        String statut,
        LocalDateTime dateCreation) {
}
