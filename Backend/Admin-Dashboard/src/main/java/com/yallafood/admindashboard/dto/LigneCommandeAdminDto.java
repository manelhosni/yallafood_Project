package com.yallafood.admindashboard.dto;

import java.math.BigDecimal;

public record LigneCommandeAdminDto(
        Long id,
        String platId,
        int quantite,
        BigDecimal prix,
        BigDecimal sousTotal) {

    public String prixLabel() {
        return amountLabel(prix);
    }

    public String sousTotalLabel() {
        return amountLabel(sousTotal);
    }

    private static String amountLabel(BigDecimal amount) {
        if (amount == null) return "— TND";
        var format = java.text.NumberFormat.getNumberInstance(java.util.Locale.forLanguageTag("fr-TN"));
        format.setMinimumFractionDigits(3);
        format.setMaximumFractionDigits(3);
        return format.format(amount) + " TND";
    }
}
