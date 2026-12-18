package com.yallafood.commandeservice.service;

import com.yallafood.commandeservice.client.MenuClient;
import com.yallafood.commandeservice.client.NotificationClient;
import com.yallafood.commandeservice.client.RestaurantClient;
import com.yallafood.commandeservice.dto.CommandeValidationRequest;
import com.yallafood.commandeservice.dto.CommandeValidationResponse;
import com.yallafood.commandeservice.dto.MenuResponse;
import com.yallafood.commandeservice.dto.NotificationRequest;
import com.yallafood.commandeservice.dto.NotificationResponse;
import com.yallafood.commandeservice.dto.RestaurantResponse;
import com.yallafood.commandeservice.messaging.CommandeEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CommandeCommunicationService {

    private final RestaurantClient restaurantClient;
    private final MenuClient menuClient;
    private final NotificationClient notificationClient;
    private final CommandeEventPublisher eventPublisher;

    public CommandeCommunicationService(
            RestaurantClient restaurantClient,
            MenuClient menuClient,
            NotificationClient notificationClient,
            CommandeEventPublisher eventPublisher) {
        this.restaurantClient = restaurantClient;
        this.menuClient = menuClient;
        this.notificationClient = notificationClient;
        this.eventPublisher = eventPublisher;
    }

    public CommandeValidationResponse validate(CommandeValidationRequest request) {
        RestaurantResponse restaurant = restaurantClient.findById(request.restaurantId());
        MenuResponse menuResponse = menuClient.findById(request.menuId());
        MenuResponse.MenuItem menu = menuResponse.menu();

        if (menu == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Menu introuvable : " + request.menuId());
        }
        if (menu.restaurantId() == null || menu.restaurantId() != request.restaurantId().longValue()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Le menu ne correspond pas au restaurant demandé.");
        }
        return new CommandeValidationResponse(restaurant, menu);
    }

    public void validateAndPublish(CommandeValidationRequest request) {
        validate(request);
        eventPublisher.publishValidated(request.restaurantId(), request.menuId());
    }

    public NotificationResponse validateAndNotify(CommandeValidationRequest request) {
        CommandeValidationResponse validation = validate(request);
        NotificationRequest notification = new NotificationRequest(
                "COMMANDE_VALIDEE",
                request.menuId().toString(),
                "Commande validée pour le restaurant " + validation.restaurant().nom()
                        + " et le menu " + validation.menu().nom());
        return notificationClient.send(notification);
    }
}
