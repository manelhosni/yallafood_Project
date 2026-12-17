package com.yallafood.commandeservice.dto;

public record CommandeValidationResponse(
        RestaurantResponse restaurant,
        MenuResponse.MenuItem menu) {
}
