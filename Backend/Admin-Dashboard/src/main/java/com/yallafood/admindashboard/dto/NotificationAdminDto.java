package com.yallafood.admindashboard.dto;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public record NotificationAdminDto(
        String id,
        String userId,
        String type,
        String titre,
        String message,
        String referenceId,
        Instant dateCreation,
        boolean lu,
        String statut,
        String status,
        Instant receivedAt,
        String recipientRole,
        String recipientId,
        Long orderId,
        String statutCommande,
        Instant createdAt,
        Instant updatedAt) {

    public NotificationAdminDto(
            String id,
            String userId,
            String type,
            String titre,
            String message,
            String referenceId,
            Instant dateCreation,
            boolean lu,
            String statut,
            String status,
            Instant receivedAt) {
        this(id, userId, type, titre, message, referenceId, dateCreation, lu, statut, status, receivedAt,
                null, userId, parseOrderId(referenceId), null, dateCreation, dateCreation);
    }

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.FRENCH)
                    .withZone(ZoneId.of("Africa/Tunis"));

    public String dateLabel() {
        Instant date = updatedAt == null ? dateCreation : updatedAt;
        return date == null ? "Date indisponible" : DATE_FORMAT.format(date);
    }

    public String iconLabel() {
        if (type == null) return "i";
        if (type.startsWith("COMMANDE")) return "C";
        if (type.startsWith("LIVRAISON")) return "L";
        return "i";
    }

    private static Long parseOrderId(String value) {
        if (value == null || !value.matches("[0-9]+")) return null;
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
