package com.yallafood.restaurantservice.dto;

import java.time.LocalTime;

public record RestaurantResponse(
        Integer id,
        String nom,
        String adresse,
        String telephone,
        LocalTime horaireOuverture,
        LocalTime horaireFermeture,
        Integer idRestaurateur,
        boolean disponible) {
}
