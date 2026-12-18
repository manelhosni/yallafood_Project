package com.yallafood.livraisonservice.service;

import com.yallafood.livraisonservice.client.CommandeClient;
import com.yallafood.livraisonservice.client.NotificationClient;
import com.yallafood.livraisonservice.dto.CommandeValidationRequest;
import com.yallafood.livraisonservice.dto.CommandeValidationResponse;
import com.yallafood.livraisonservice.dto.NotificationResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LivraisonCommunicationServiceTests {

    @Mock
    private CommandeClient commandeClient;

    @Mock
    private NotificationClient notificationClient;

    @InjectMocks
    private LivraisonCommunicationService service;

    @Test
    void validatesOrderAndNotifiesSynchronously() {
        var request = new CommandeValidationRequest(1, 1);
        var order = new CommandeValidationResponse(
                new CommandeValidationResponse.Restaurant(1, "Chez Yalla", "Tunis", null, 1),
                new CommandeValidationResponse.Menu(1L, "Couscous", "Plat", 20.0, 1L, null));
        when(commandeClient.validate(1, 1)).thenReturn(order);
        when(notificationClient.send(any()))
                .thenReturn(new NotificationResponse("n1", "LIVRAISON_VALIDEE", "1", "ACCEPTED", Instant.now()));

        var result = service.validateOrderAndNotify(request);

        assertEquals(order, result.commande());
        assertEquals("ACCEPTED", result.notification().status());
        verify(commandeClient).validate(1, 1);
        verify(notificationClient).send(any());
    }
}
