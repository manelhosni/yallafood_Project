package com.yallafood.menuservice.controller;

import com.yallafood.menuservice.client.RestaurantClient;
import com.yallafood.menuservice.dto.RestaurantResponse;
import com.yallafood.menuservice.messaging.MenuEventPublisher;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MenuControllerTests {

    @Test
    void enrichesMenuWithRestaurantFetchedThroughFeign() {
        RestaurantClient restaurantClient = mock(RestaurantClient.class);
        MenuEventPublisher eventPublisher = mock(MenuEventPublisher.class);
        when(restaurantClient.findById(1))
                .thenReturn(new RestaurantResponse(1, "Chez Yalla", "Tunis", "123", 1));
        MenuController controller = new MenuController(restaurantClient, eventPublisher);

        var response = controller.getMenuById(1L);
        var menu = (java.util.Map<?, ?>) response.get("menu");

        assertEquals("Chez Yalla", ((RestaurantResponse) menu.get("restaurant")).nom());
        verify(restaurantClient).findById(1);
        verify(eventPublisher).publishViewed(1L, "Couscous Royal");
    }
}
