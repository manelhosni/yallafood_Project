package com.yallafood.livraisonservice.service;

import com.yallafood.livraisonservice.client.CommandeClient;
import com.yallafood.livraisonservice.dto.CommandeValidationRequest;
import com.yallafood.livraisonservice.dto.CommandeValidationResponse;
import org.springframework.stereotype.Service;

@Service
public class LivraisonCommunicationService {

    private final CommandeClient commandeClient;
    public LivraisonCommunicationService(CommandeClient commandeClient) {
        this.commandeClient = commandeClient;
    }

    public CommandeValidationResponse validateOrder(CommandeValidationRequest request) {
        return commandeClient.validate(request.restaurantId(), request.menuId());
    }

}
