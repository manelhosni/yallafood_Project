package com.yallafood.commandeservice.service;

import com.yallafood.commandeservice.client.MenuClient;
import com.yallafood.commandeservice.client.NotificationClient;
import com.yallafood.commandeservice.client.RestaurantClient;
import com.yallafood.commandeservice.messaging.CommandeEventPublisher;
import com.yallafood.commandeservice.dto.CommandeValidationRequest;
import com.yallafood.commandeservice.dto.MenuResponse;
import com.yallafood.commandeservice.dto.NotificationResponse;
import com.yallafood.commandeservice.dto.RestaurantResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommandeCommunicationServiceTests {

    @Mock
    private RestaurantClient restaurantClient;

    @Mock
    private MenuClient menuClient;

    @Mock
    private NotificationClient notificationClient;

    @Mock
    private CommandeEventPublisher eventPublisher;

    @InjectMocks
    private CommandeCommunicationService service;

    @Test
    void validatesRestaurantAndMenuViaFeignClients() {
        when(restaurantClient.findById(1))
                .thenReturn(new RestaurantResponse(1, "Chez Yalla", "Tunis", null, 1));
        when(menuClient.findById(1))
                .thenReturn(new MenuResponse("8085",
                        new MenuResponse.MenuItem(1L, "Couscous", "Plat", 20.0, 1L, null), null));

        var result = service.validate(new CommandeValidationRequest(1, 1));

        assertEquals("Chez Yalla", result.restaurant().nom());
        assertEquals("Couscous", result.menu().nom());
        verify(restaurantClient).findById(1);
        verify(menuClient).findById(1);
    }

    @Test
    void rejectsMenuThatBelongsToAnotherRestaurant() {
        when(restaurantClient.findById(1))
                .thenReturn(new RestaurantResponse(1, "Chez Yalla", "Tunis", null, 1));
        when(menuClient.findById(2))
                .thenReturn(new MenuResponse("8085",
                        new MenuResponse.MenuItem(2L, "Pizza", "Plat", 15.0, 2L, null), null));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.validate(new CommandeValidationRequest(1, 2)));

        assertEquals(409, exception.getStatusCode().value());
    }

    @Test
    void sendsNotificationOnlyAfterSuccessfulValidation() {
        when(restaurantClient.findById(1))
                .thenReturn(new RestaurantResponse(1, "Chez Yalla", "Tunis", null, 1));
        when(menuClient.findById(1))
                .thenReturn(new MenuResponse("8085",
                        new MenuResponse.MenuItem(1L, "Couscous", "Plat", 20.0, 1L, null), null));
        when(notificationClient.send(org.mockito.ArgumentMatchers.any()))
                .thenReturn(new NotificationResponse("n1", "COMMANDE_VALIDEE", "1", "ACCEPTED", Instant.now()));

        var result = service.validateAndNotify(new CommandeValidationRequest(1, 1));

        assertEquals("ACCEPTED", result.status());
        verify(notificationClient).send(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void publishesCommandEventAfterSuccessfulValidation() {
        when(restaurantClient.findById(1))
                .thenReturn(new RestaurantResponse(1, "Chez Yalla", "Tunis", null, 1));
        when(menuClient.findById(1))
                .thenReturn(new MenuResponse("8085",
                        new MenuResponse.MenuItem(1L, "Couscous", "Plat", 20.0, 1L, null), null));

        service.validateAndPublish(new CommandeValidationRequest(1, 1));

        verify(eventPublisher).publishValidated(1, 1);
    }
}
