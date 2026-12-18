package com.yallafood.livraisonservice.dto;

public record LivraisonValidationResponse(
        CommandeValidationResponse commande,
        NotificationResponse notification) {
}
