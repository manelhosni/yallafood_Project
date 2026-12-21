package com.yallafood.admindashboard.dto;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;

public record TrackedCommandeAdminDto(
        Long orderId,
        String clientId,
        Integer restaurantId,
        String statutCommande,
        Instant updatedAt) {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.FRENCH)
                    .withZone(ZoneId.of("Africa/Tunis"));
    private static final Map<String, String> LABELS = Map.of(
            "EN_ATTENTE", "En attente",
            "ACCEPTEE", "Acceptée",
            "EN_PREPARATION", "En préparation",
            "PRETE", "Prête",
            "EN_LIVRAISON", "En livraison",
            "LIVREE", "Livrée",
            "ANNULEE", "Annulée");

    public String statutLabel() {
        return LABELS.getOrDefault(statutCommande, statutCommande);
    }

    public String statutClass() {
        return switch (statutCommande == null ? "" : statutCommande) {
            case "EN_ATTENTE" -> "status-pending";
            case "ACCEPTEE", "EN_PREPARATION", "PRETE", "EN_LIVRAISON" -> "status-active";
            case "LIVREE" -> "status-delivered";
            case "ANNULEE" -> "status-cancelled";
            default -> "status-unknown";
        };
    }

    public String updatedAtLabel() {
        return updatedAt == null ? "Date indisponible" : DATE_FORMAT.format(updatedAt);
    }
}
