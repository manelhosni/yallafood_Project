package com.yallafood.commandeservice.dto;

public record MenuResponse(String instance_port, MenuItem menu, String error) {

    public record MenuItem(
            Long id, String nom, String description, Double prix, Long restaurantId, Restaurant restaurant) {
    }

    public record Restaurant(Integer id, String nom, String adresse, String telephone, Integer idRestaurateur) {
    }
}
