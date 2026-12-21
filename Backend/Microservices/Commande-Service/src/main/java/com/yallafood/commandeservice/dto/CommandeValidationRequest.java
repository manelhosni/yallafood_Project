package com.yallafood.commandeservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CommandeValidationRequest(
        @NotNull @Positive Integer restaurantId,
        @NotNull @jakarta.validation.constraints.NotBlank String menuId) {
}
