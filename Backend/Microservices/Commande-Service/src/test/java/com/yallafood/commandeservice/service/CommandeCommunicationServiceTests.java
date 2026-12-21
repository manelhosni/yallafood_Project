package com.yallafood.commandeservice.service;

import com.yallafood.commandeservice.client.MenuClient;
import com.yallafood.commandeservice.client.RestaurantClient;
import com.yallafood.commandeservice.messaging.CommandeEventPublisher;
import com.yallafood.commandeservice.dto.CommandeValidationRequest;
import com.yallafood.commandeservice.dto.MenuResponse;
import com.yallafood.commandeservice.dto.RestaurantResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;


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
    private CommandeEventPublisher eventPublisher;

    @InjectMocks
    private CommandeCommunicationService service;

    @Test
    void validatesRestaurantAndMenuViaFeignClients() {
        when(restaurantClient.findById(1))
                .thenReturn(new RestaurantResponse(1, "Chez Yalla", "Tunis", null, 1, true));
        when(menuClient.findMenuById("menu-1"))
                .thenReturn(menu("menu-1", 1, "Couscous"));

        var result = service.validate(new CommandeValidationRequest(1, "menu-1"));

        assertEquals("Chez Yalla", result.restaurant().nom());
        assertEquals("Couscous", result.menu().nom());
        verify(restaurantClient).findById(1);
        verify(menuClient).findMenuById("menu-1");
    }

    @Test
    void rejectsMenuThatBelongsToAnotherRestaurant() {
        when(restaurantClient.findById(1))
                .thenReturn(new RestaurantResponse(1, "Chez Yalla", "Tunis", null, 1, true));
        when(menuClient.findMenuById("menu-2"))
                .thenReturn(menu("menu-2", 2, "Pizza"));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.validate(new CommandeValidationRequest(1, "menu-2")));

        assertEquals(409, exception.getStatusCode().value());
    }

    @Test
    void publishesCommandEventAfterSuccessfulValidation() {
        when(restaurantClient.findById(1))
                .thenReturn(new RestaurantResponse(1, "Chez Yalla", "Tunis", null, 1, true));
        when(menuClient.findMenuById("menu-1"))
                .thenReturn(menu("menu-1", 1, "Couscous"));

        service.validateAndPublish(new CommandeValidationRequest(1, "menu-1"));

        verify(eventPublisher).publishValidated(1, "menu-1");
    }

    private MenuResponse menu(String id, Integer restaurantId, String nom) {
        return new MenuResponse("8085",
                new MenuResponse.Menu(id, restaurantId, nom, null, "ACTIF", null, null, null), null);
    }
}
