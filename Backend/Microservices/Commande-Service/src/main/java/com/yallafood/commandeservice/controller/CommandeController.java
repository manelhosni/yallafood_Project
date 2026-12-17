package com.yallafood.commandeservice.controller;

import com.yallafood.commandeservice.dto.CommandeValidationRequest;
import com.yallafood.commandeservice.dto.CommandeValidationResponse;
import com.yallafood.commandeservice.dto.AsyncEventResponse;
import com.yallafood.commandeservice.dto.NotificationResponse;
import com.yallafood.commandeservice.service.CommandeCommunicationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CommandeController {

    private final CommandeCommunicationService communicationService;

    public CommandeController(CommandeCommunicationService communicationService) {
        this.communicationService = communicationService;
    }

    @Value("${server.port}")
    private String port;

    @GetMapping("/commandes/test")
    public String tester() {
        return "Commande-Service fonctionne correctement sur le port : " + port;
    }

    @GetMapping("/commandes/validation")
    public CommandeValidationResponse validate(
            @RequestParam Integer restaurantId, @RequestParam Integer menuId) {
        return communicationService.validate(new CommandeValidationRequest(restaurantId, menuId));
    }

    @PostMapping("/commandes/validation/notification")
    public NotificationResponse validateAndNotify(
            @Valid @RequestBody CommandeValidationRequest request) {
        return communicationService.validateAndNotify(request);
    }

    @PostMapping("/commandes/validation/async")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public AsyncEventResponse validateAndPublish(@Valid @RequestBody CommandeValidationRequest request) {
        communicationService.validateAndPublish(request);
        return new AsyncEventResponse(
                "commande.validated",
                "ACCEPTED",
                "La commande a été validée et transmise aux services abonnés.");
    }
}
