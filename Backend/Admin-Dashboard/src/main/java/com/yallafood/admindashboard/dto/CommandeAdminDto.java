package com.yallafood.admindashboard.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public record CommandeAdminDto(
        Long id,
        String clientId,
        Integer restaurantId,
        String mode,
        String adresseLivraison,
        BigDecimal fraisLivraison,
        List<LigneCommandeAdminDto> lignesCommande,
        BigDecimal montantTotal,
        Instant dateCommande,
        String statut) {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.FRENCH)
                    .withZone(ZoneId.of("Africa/Tunis"));
    private static final Map<String, String> STATUS_LABELS = Map.of(
            "EN_ATTENTE", "En attente",
            "ACCEPTEE", "Acceptée",
            "EN_PREPARATION", "En préparation",
            "PRETE", "Prête",
            "EN_LIVRAISON", "En livraison",
            "LIVREE", "Livrée",
            "ANNULEE", "Annulée");
    private static final Map<String, List<String>> NEXT_STATUSES = Map.of(
            "EN_ATTENTE", List.of("ACCEPTEE", "ANNULEE"),
            "ACCEPTEE", List.of("EN_PREPARATION", "ANNULEE"),
            "EN_PREPARATION", List.of("PRETE"),
            "PRETE", List.of("EN_LIVRAISON"),
            "EN_LIVRAISON", List.of("LIVREE"),
            "LIVREE", List.of(),
            "ANNULEE", List.of());

    public CommandeAdminDto {
        lignesCommande = lignesCommande == null ? List.of() : List.copyOf(lignesCommande);
    }

    public String dateLabel() {
        return dateCommande == null ? "Date indisponible" : DATE_FORMAT.format(dateCommande);
    }

    public String totalLabel() {
        return amountLabel(montantTotal);
    }

    public String statutLabel() {
        return STATUS_LABELS.getOrDefault(statut, statut == null ? "Inconnu" : statut);
    }

    public String statutClass() {
        return switch (statut == null ? "" : statut) {
            case "EN_ATTENTE" -> "status-pending";
            case "ACCEPTEE" -> "status-accepted";
            case "EN_PREPARATION", "PRETE" -> "status-preparing";
            case "EN_LIVRAISON" -> "status-delivery";
            case "LIVREE" -> "status-delivered";
            case "ANNULEE" -> "status-cancelled";
            default -> "status-unknown";
        };
    }

    public List<String> nextStatuses() {
        return NEXT_STATUSES.getOrDefault(statut, List.of());
    }

    public String statusLabel(String status) {
        return STATUS_LABELS.getOrDefault(status, status);
    }

    private static String amountLabel(BigDecimal amount) {
        if (amount == null) return "— TND";
        var format = java.text.NumberFormat.getNumberInstance(Locale.forLanguageTag("fr-TN"));
        format.setMinimumFractionDigits(3);
        format.setMaximumFractionDigits(3);
        return format.format(amount) + " TND";
    }
}
