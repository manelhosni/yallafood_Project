package com.yallafood.livraisonservice.dto;

public record CommandeValidationResponse(Restaurant restaurant, Menu menu) {

    public record Restaurant(Integer id, String nom, String adresse, String telephone, Integer idRestaurateur) {
    }

    public record Menu(Long id, String nom, String description, Double prix, Long restaurantId, Restaurant restaurant) {
    }
}
