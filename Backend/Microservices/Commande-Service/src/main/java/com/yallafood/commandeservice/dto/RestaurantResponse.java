package com.yallafood.commandeservice.dto;

public record RestaurantResponse(
        Integer id,
        String nom,
        String adresse,
        String telephone,
        Integer idRestaurateur,
        boolean disponible) {
}
