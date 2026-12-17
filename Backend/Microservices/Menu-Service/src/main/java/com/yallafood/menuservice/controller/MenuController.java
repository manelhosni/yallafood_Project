package com.yallafood.menuservice.controller;

import com.yallafood.menuservice.client.RestaurantClient;
import com.yallafood.menuservice.dto.RestaurantResponse;
import com.yallafood.menuservice.messaging.MenuEventPublisher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/menus")
public class MenuController {

    private final RestaurantClient restaurantClient;
    private final MenuEventPublisher eventPublisher;

    @Value("${server.port}")
    private String port;

    public MenuController(RestaurantClient restaurantClient, MenuEventPublisher eventPublisher) {
        this.restaurantClient = restaurantClient;
        this.eventPublisher = eventPublisher;
    }

    @GetMapping("/test")
    public String tester() {
        return "Menu-Service fonctionne correctement sur le port : " + port;
    }

    @GetMapping("/status")
    public Map<String, String> status() {
        Map<String, String> info = new HashMap<>();
        info.put("service", "MENU-SERVICE");
        info.put("port", port);
        info.put("status", "UP");
        return info;
    }

    @GetMapping
    public Map<String, Object> getAllMenus() {
        Map<String, Object> response = new HashMap<>();
        response.put("instance_port", port);
        response.put("menus", getSampleMenus());
        return response;
    }

    @GetMapping("/{id}")
    public Map<String, Object> getMenuById(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();
        response.put("instance_port", port);

        List<Map<String, Object>> menus = getSampleMenus();
        Map<String, Object> menu = menus.stream()
                .filter(m -> m.get("id").equals(id))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Menu non trouvé avec l'id : " + id));

        Integer restaurantId = Math.toIntExact((Long) menu.get("restaurantId"));
        RestaurantResponse restaurant = restaurantClient.findById(restaurantId);
        menu.put("restaurant", restaurant);
        response.put("menu", menu);
        eventPublisher.publishViewed((Long) menu.get("id"), (String) menu.get("nom"));
        return response;
    }

    private List<Map<String, Object>> getSampleMenus() {
        Map<String, Object> m1 = new HashMap<>();
        m1.put("id", 1L);
        m1.put("nom", "Couscous Royal");
        m1.put("description", "Couscous traditionnel aux sept légumes et viandes");
        m1.put("prix", 85.0);
        m1.put("restaurantId", 1L);

        Map<String, Object> m2 = new HashMap<>();
        m2.put("id", 2L);
        m2.put("nom", "Pizza Margherita");
        m2.put("description", "Sauce tomate, mozzarella di bufala et basilic frais");
        m2.put("prix", 70.0);
        m2.put("restaurantId", 2L);

        Map<String, Object> m3 = new HashMap<>();
        m3.put("id", 3L);
        m3.put("nom", "Plateau Sushi Mix");
        m3.put("description", "Assortiment de 18 pièces sushis et makis");
        m3.put("prix", 140.0);
        m3.put("restaurantId", 3L);

        return Arrays.asList(m1, m2, m3);
    }
}
