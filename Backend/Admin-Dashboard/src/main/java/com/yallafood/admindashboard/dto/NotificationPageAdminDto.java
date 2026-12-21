package com.yallafood.admindashboard.dto;

import java.util.List;

public record NotificationPageAdminDto(
        List<NotificationAdminDto> content,
        long totalElements,
        int totalPages,
        int size,
        int number,
        int numberOfElements,
        boolean first,
        boolean last,
        boolean empty) {
}
