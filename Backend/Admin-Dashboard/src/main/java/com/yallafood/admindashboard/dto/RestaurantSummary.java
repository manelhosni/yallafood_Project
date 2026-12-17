package com.yallafood.admindashboard.dto;

import java.time.LocalTime;

public record RestaurantSummary(
        Integer id,
        String nom,
        String adresse,
        String telephone,
        LocalTime horaireOuverture,
        LocalTime horaireFermeture,
        Integer idRestaurateur,
        boolean disponible) {
}
