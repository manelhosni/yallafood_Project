package com.yallafood.livraisonservice.service;

import com.yallafood.livraisonservice.client.CommandeClient;
import com.yallafood.livraisonservice.client.NotificationClient;
import com.yallafood.livraisonservice.dto.CommandeValidationRequest;
import com.yallafood.livraisonservice.dto.CommandeValidationResponse;
import com.yallafood.livraisonservice.dto.LivraisonValidationResponse;
import com.yallafood.livraisonservice.dto.NotificationRequest;
import com.yallafood.livraisonservice.dto.NotificationResponse;
import org.springframework.stereotype.Service;

@Service
public class LivraisonCommunicationService {

    private final CommandeClient commandeClient;
    private final NotificationClient notificationClient;

    public LivraisonCommunicationService(CommandeClient commandeClient, NotificationClient notificationClient) {
        this.commandeClient = commandeClient;
        this.notificationClient = notificationClient;
    }

    public CommandeValidationResponse validateOrder(CommandeValidationRequest request) {
        return commandeClient.validate(request.restaurantId(), request.menuId());
    }

    public LivraisonValidationResponse validateOrderAndNotify(CommandeValidationRequest request) {
        CommandeValidationResponse order = validateOrder(request);
        NotificationResponse notification = notificationClient.send(new NotificationRequest(
                "LIVRAISON_VALIDEE",
                request.menuId().toString(),
                "Livraison validée pour le restaurant " + order.restaurant().nom()));
        return new LivraisonValidationResponse(order, notification);
    }
}
