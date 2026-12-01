package com.yallafood.livraisonservice.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LivraisonController {

    private final String port;

    public LivraisonController(@Value("${server.port}") String port) {
        this.port = port;
    }

    @GetMapping("/livraisons/test")
    public String test() {
        return "Livraison-Service fonctionne correctement sur le port : " + port;
    }
}
