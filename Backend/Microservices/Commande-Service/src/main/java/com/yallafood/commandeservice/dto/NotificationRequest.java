package com.yallafood.commandeservice.dto;

public record NotificationRequest(String type, String referenceId, String message) {
}
