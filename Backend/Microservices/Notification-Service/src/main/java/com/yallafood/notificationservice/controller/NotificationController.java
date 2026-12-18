package com.yallafood.notificationservice.controller;

import com.yallafood.notificationservice.dto.NotificationRequest;
import com.yallafood.notificationservice.dto.NotificationResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

@RestController
public class NotificationController {

    private final String port;

    public NotificationController(@Value("${server.port}") String port) {
        this.port = port;
    }

    @GetMapping("/")
    public String accueil() {
        return "Notification-Service est opérationnel sur le port : " + port;
    }

    @GetMapping("/notifications/test")
    public String tester() {
        return "Notification-Service fonctionne correctement sur le port : " + port;
    }

    @PostMapping("/notifications")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public NotificationResponse receive(@Valid @RequestBody NotificationRequest request) {
        return new NotificationResponse(
                UUID.randomUUID().toString(), request.type(), request.referenceId(), "ACCEPTED", Instant.now());
    }
}
