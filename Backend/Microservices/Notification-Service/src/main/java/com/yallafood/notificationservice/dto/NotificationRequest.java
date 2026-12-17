package com.yallafood.notificationservice.dto;

import jakarta.validation.constraints.NotBlank;

public record NotificationRequest(
        @NotBlank String type,
        @NotBlank String referenceId,
        @NotBlank String message) {
}
