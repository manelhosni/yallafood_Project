package com.yallafood.commandeservice.dto;

import java.math.BigDecimal;

public record LigneCommandeResponse(
        Long id,
        String platId,
        int quantite,
        BigDecimal prix,
        BigDecimal sousTotal) {
}
