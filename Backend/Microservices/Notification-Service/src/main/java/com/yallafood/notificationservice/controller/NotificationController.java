package com.yallafood.notificationservice.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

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
}
