package com.yallafood.commandeservice.messaging;

import java.util.List;

public record CommandeValidatedEvent(
        Long commandeId,
        String clientId,
        Integer restaurantId,
        List<String> platIds) {
}
