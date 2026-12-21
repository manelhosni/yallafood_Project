package com.yallafood.admindashboard.dto;

import java.math.BigDecimal;
import java.util.List;

public record CommandeRequestAdminDto(
        String clientId,
        Integer restaurantId,
        String mode,
        String adresseLivraison,
        BigDecimal fraisLivraison,
        List<LigneCommandeRequestAdminDto> lignesCommande) {
}
