package com.yallafood.admindashboard.dto;

import java.math.BigDecimal;
import java.util.Locale;

public record CommandePlatOptionAdminDto(
        Integer restaurantId,
        String menuId,
        String menuNom,
        String platId,
        String platNom,
        BigDecimal prix) {

    public String label() {
        return menuNom + " · " + platNom;
    }

    public String prixLabel() {
        var format = java.text.NumberFormat.getNumberInstance(Locale.forLanguageTag("fr-TN"));
        format.setMinimumFractionDigits(3);
        format.setMaximumFractionDigits(3);
        return format.format(prix) + " TND";
    }
}
