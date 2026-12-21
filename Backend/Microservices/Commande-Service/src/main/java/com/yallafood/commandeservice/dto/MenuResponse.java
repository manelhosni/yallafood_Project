package com.yallafood.commandeservice.dto;

import java.time.LocalDateTime;

public record MenuResponse(String instance_port, Menu menu, String error) {

    public record Menu(
            String id,
            Integer restaurantId,
            String nom,
            String description,
            String statut,
            LocalDateTime dateCreation,
            String imageUrl,
            Restaurant restaurant) {
    }

    public record Restaurant(Integer id, String nom, String adresse, String telephone, Integer idRestaurateur) {
    }
}
