package com.yallafood.commandeservice.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CommandeController {

    @Value("${server.port}")
    private String port;

    @GetMapping("/commandes/test")
    public String tester() {
        return "Commande-Service fonctionne correctement sur le port : " + port;
    }
}
