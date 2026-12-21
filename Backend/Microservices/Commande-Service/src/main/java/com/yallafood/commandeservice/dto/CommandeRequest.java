package com.yallafood.commandeservice.dto;

import com.yallafood.commandeservice.entity.ModeCommande;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record CommandeRequest(
        @NotBlank @Size(max = 100) String clientId,
        @NotNull @Positive Integer restaurantId,
        @NotNull ModeCommande mode,
        @Size(max = 500) String adresseLivraison,
        @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal fraisLivraison,
        @NotEmpty @Valid List<LigneCommandeRequest> lignesCommande) {
}
