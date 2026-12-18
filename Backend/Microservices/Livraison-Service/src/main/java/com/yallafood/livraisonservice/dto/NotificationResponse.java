package com.yallafood.livraisonservice.dto;

import java.time.Instant;

public record NotificationResponse(String id, String type, String referenceId, String status, Instant receivedAt) {
}
