package com.yallafood.menuservice.dto;

import com.yallafood.menuservice.entity.StatutMenu;

import java.time.LocalDateTime;

public record MenuResponse(
        String id,
        Integer restaurantId,
        String nom,
        String description,
        StatutMenu statut,
        LocalDateTime dateCreation,
        String imageUrl,
        RestaurantResponse restaurant) {
}
