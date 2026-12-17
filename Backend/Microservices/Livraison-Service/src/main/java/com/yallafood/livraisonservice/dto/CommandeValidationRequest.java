package com.yallafood.livraisonservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CommandeValidationRequest(
        @NotNull @Positive Integer restaurantId,
        @NotNull @Positive Integer menuId) {
}
