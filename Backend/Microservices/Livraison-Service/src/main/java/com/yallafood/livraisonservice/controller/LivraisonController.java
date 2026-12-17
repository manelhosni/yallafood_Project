package com.yallafood.livraisonservice.controller;

import com.yallafood.livraisonservice.dto.CommandeValidationRequest;
import com.yallafood.livraisonservice.dto.CommandeValidationResponse;
import com.yallafood.livraisonservice.dto.LivraisonValidationResponse;
import com.yallafood.livraisonservice.service.LivraisonCommunicationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LivraisonController {

    private final String port;

    private final LivraisonCommunicationService communicationService;

    public LivraisonController(
            @Value("${server.port}") String port, LivraisonCommunicationService communicationService) {
        this.port = port;
        this.communicationService = communicationService;
    }

    @GetMapping("/livraisons/test")
    public String test() {
        return "Livraison-Service fonctionne correctement sur le port : " + port;
    }

    @GetMapping("/livraisons/validation-commande")
    public CommandeValidationResponse validateOrder(
            @RequestParam Integer restaurantId, @RequestParam Integer menuId) {
        return communicationService.validateOrder(new CommandeValidationRequest(restaurantId, menuId));
    }

    @PostMapping("/livraisons/validation-commande/notification")
    public LivraisonValidationResponse validateOrderAndNotify(
            @Valid @RequestBody CommandeValidationRequest request) {
        return communicationService.validateOrderAndNotify(request);
    }
}
