package com.yallafood.admindashboard.service;

import com.yallafood.admindashboard.dto.CategorieAdminDto;
import com.yallafood.admindashboard.dto.MenuAdminDto;
import com.yallafood.admindashboard.dto.MenuAdminView;
import com.yallafood.admindashboard.dto.PlatAdminDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class MenuAdminService {

    private final RestClient restClient;

    public MenuAdminService(
            RestClient.Builder restClientBuilder,
            @Value("${api.gateway-url:http://localhost:8087}") String gatewayUrl,
            OAuth2AuthorizedClientManager authorizedClientManager) {
        this.restClient = restClientBuilder
                .baseUrl(gatewayUrl)
                .requestInterceptor((request, body, execution) -> {
                    Authentication principal = SecurityContextHolder.getContext().getAuthentication();
                    if (principal == null) {
                        throw new IllegalStateException("Aucune session Keycloak pour appeler l'API Gateway.");
                    }
                    OAuth2AuthorizedClient client = authorizedClientManager.authorize(
                            OAuth2AuthorizeRequest.withClientRegistrationId("keycloak-dashboard")
                                    .principal(principal)
                                    .build());
                    if (client == null) {
                        throw new IllegalStateException(
                                "Impossible d'obtenir un jeton Keycloak pour l'API Gateway.");
                    }
                    request.getHeaders().setBearerAuth(client.getAccessToken().getTokenValue());
                    return execution.execute(request, body);
                })
                .build();
    }

    public List<MenuAdminView> getMenus() {
        MenuListEnvelope response = restClient.get()
                .uri("/menus")
                .retrieve()
                .body(MenuListEnvelope.class);
        if (response == null || response.menus() == null) {
            return List.of();
        }

        List<MenuAdminView> views = new ArrayList<>();
        for (MenuAdminDto menu : response.menus()) {
            MenuCompleteEnvelope complete = restClient.get()
                    .uri("/menus/{id}/complet", menu.id())
                    .retrieve()
                    .body(MenuCompleteEnvelope.class);
            List<CategorieAdminDto> categories = complete.menu().categories().stream()
                    .map(category -> new CategorieAdminDto(
                            category.categorie().id(),
                            category.categorie().menuId(),
                            category.categorie().nom(),
                            category.categorie().ordre(),
                            category.plats()))
                    .toList();
            views.add(new MenuAdminView(menu, categories));
        }
        return views;
    }

    public void createMenu(Integer restaurantId, String nom, String description, String statut) {
        Map<String, Object> body = new HashMap<>();
        body.put("restaurantId", restaurantId);
        body.put("nom", nom);
        body.put("description", description);
        body.put("statut", statut);
        restClient.post().uri("/menus").body(body).retrieve().toBodilessEntity();
    }

    public void updateMenu(String id, Integer restaurantId, String nom, String description, String statut) {
        Map<String, Object> body = new HashMap<>();
        body.put("restaurantId", restaurantId);
        body.put("nom", nom);
        body.put("description", description);
        body.put("statut", statut);
        restClient.put().uri("/menus/{id}", id).body(body).retrieve().toBodilessEntity();
    }

    public void deleteMenu(String id) {
        restClient.delete().uri("/menus/{id}", id).retrieve().toBodilessEntity();
    }

    public void createCategorie(String menuId, String nom, int ordre) {
        restClient.post().uri("/menus/{id}/categories", menuId)
                .body(Map.of("nom", nom, "ordre", ordre)).retrieve().toBodilessEntity();
    }

    public void updateCategorie(String id, String nom, int ordre) {
        restClient.put().uri("/menus/categories/{id}", id)
                .body(Map.of("nom", nom, "ordre", ordre)).retrieve().toBodilessEntity();
    }

    public void deleteCategorie(String id) {
        restClient.delete().uri("/menus/categories/{id}", id).retrieve().toBodilessEntity();
    }

    public void createPlat(
            String categorieId,
            String nom,
            String description,
            double prix,
            String imageUrl,
            boolean disponible,
            int tempsPreparation,
            String allergenes) {
        Map<String, Object> body = platBody(
                nom, description, prix, imageUrl, disponible, tempsPreparation, allergenes);
        restClient.post().uri("/menus/categories/{id}/plats", categorieId)
                .body(body).retrieve().toBodilessEntity();
    }

    public void updatePlat(
            String id,
            String nom,
            String description,
            double prix,
            String imageUrl,
            boolean disponible,
            int tempsPreparation,
            String allergenes) {
        restClient.put().uri("/menus/plats/{id}", id)
                .body(platBody(nom, description, prix, imageUrl, disponible, tempsPreparation, allergenes))
                .retrieve().toBodilessEntity();
    }

    public void deletePlat(String id) {
        restClient.delete().uri("/menus/plats/{id}", id).retrieve().toBodilessEntity();
    }

    private static Map<String, Object> platBody(
            String nom,
            String description,
            double prix,
            String imageUrl,
            boolean disponible,
            int tempsPreparation,
            String allergenes) {
        Map<String, Object> body = new HashMap<>();
        body.put("nom", nom);
        body.put("description", description);
        body.put("prix", prix);
        body.put("imageUrl", imageUrl);
        body.put("disponible", disponible);
        body.put("tempsPreparation", tempsPreparation);
        body.put("allergenes", allergenes);
        return body;
    }

    private record MenuListEnvelope(String instance_port, List<MenuAdminDto> menus) {
    }

    private record MenuCompleteEnvelope(String instance_port, MenuCompleteDto menu) {
    }

    private record MenuCompleteDto(MenuAdminDto menu, List<CategorieCompleteDto> categories) {
    }

    private record CategorieCompleteDto(CategorieAdminDto categorie, List<PlatAdminDto> plats) {
    }
}
