package com.yallafood.admindashboard.dto;

public record NotificationRequestAdminDto(
        String userId,
        String type,
        String titre,
        String message,
        String referenceId) {
}
