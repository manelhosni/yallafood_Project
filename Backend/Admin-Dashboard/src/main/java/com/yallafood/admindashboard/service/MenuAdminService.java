package com.yallafood.admindashboard.service;

import com.yallafood.admindashboard.dto.CategorieAdminDto;
import com.yallafood.admindashboard.dto.MenuAdminDto;
import com.yallafood.admindashboard.dto.MenuAdminView;
import com.yallafood.admindashboard.dto.PlatAdminDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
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

    public List<CategorieAdminDto> getCategories() {
        List<CategoryRecord> categories = restClient.get()
                .uri("/menus/categories")
                .retrieve()
                .body(new org.springframework.core.ParameterizedTypeReference<List<CategoryRecord>>() { });
        if (categories == null) {
            return List.of();
        }
        return categories.stream()
                .map(category -> new CategorieAdminDto(
                        category.id(), category.menuId(), category.nom(), category.ordre(), List.of()))
                .toList();
    }

    public void createMenu(
            Integer restaurantId,
            String nom,
            String description,
            String statut,
            List<String> categorieIds) {
        Map<String, Object> body = new HashMap<>();
        body.put("restaurantId", restaurantId);
        body.put("nom", nom);
        body.put("description", description);
        body.put("statut", statut);
        body.put("categorieIds", categorieIds == null ? List.of() : categorieIds);
        restClient.post().uri("/menus").body(body).retrieve().toBodilessEntity();
    }

    public void updateMenu(
            String id,
            Integer restaurantId,
            String nom,
            String description,
            String statut,
            List<String> categorieIds) {
        Map<String, Object> body = new HashMap<>();
        body.put("restaurantId", restaurantId);
        body.put("nom", nom);
        body.put("description", description);
        body.put("statut", statut);
        body.put("categorieIds", categorieIds == null ? List.of() : categorieIds);
        restClient.put().uri("/menus/{id}", id).body(body).retrieve().toBodilessEntity();
    }

    public void deleteMenu(String id) {
        restClient.delete().uri("/menus/{id}", id).retrieve().toBodilessEntity();
    }

    public void createCategorie(String nom, int ordre) {
        restClient.post().uri("/menus/categories")
                .body(Map.of("nom", nom, "ordre", ordre)).retrieve().toBodilessEntity();
    }

    public void updateCategorie(String id, String nom, int ordre) {
        restClient.put().uri("/menus/categories/{id}", id)
                .body(Map.of("nom", nom, "ordre", ordre)).retrieve().toBodilessEntity();
    }

    public void deleteCategorie(String id) {
        restClient.delete().uri("/menus/categories/{id}", id).retrieve().toBodilessEntity();
    }

    public String createPlat(
            String menuId,
            List<String> categorieIds,
            String nom,
            String description,
            double prix,
            boolean disponible,
            int tempsPreparation,
            String allergenes) {
        Map<String, Object> body = platBody(nom, description, prix, disponible, tempsPreparation, allergenes);
        body.put("categorieIds", categorieIds);
        PlatAdminDto created = restClient.post().uri("/menus/{id}/plats", menuId)
                .body(body).retrieve().body(PlatAdminDto.class);
        return requireCreatedId(created);
    }

    public void updatePlat(
            String menuId,
            String id,
            List<String> categorieIds,
            String nom,
            String description,
            double prix,
            boolean disponible,
            int tempsPreparation,
            String allergenes) {
        Map<String, Object> body = platBody(nom, description, prix, disponible, tempsPreparation, allergenes);
        body.put("categorieIds", categorieIds);
        restClient.put().uri("/menus/{menuId}/plats/{id}", menuId, id)
                .body(body)
                .retrieve().toBodilessEntity();
    }

    public void deletePlat(String id) {
        restClient.delete().uri("/menus/plats/{id}", id).retrieve().toBodilessEntity();
    }

    public ResponseEntity<byte[]> getPlatImage(String id) {
        return restClient.get().uri("/menus/plats/{id}/image", id)
                .retrieve().toEntity(byte[].class);
    }

    private static String requireCreatedId(PlatAdminDto created) {
        if (created == null || created.id() == null) {
            throw new IllegalStateException("Le Menu-Service n'a pas renvoyé l'identifiant du plat créé.");
        }
        return created.id();
    }

    private static Map<String, Object> platBody(
            String nom,
            String description,
            double prix,
            boolean disponible,
            int tempsPreparation,
            String allergenes) {
        Map<String, Object> body = new HashMap<>();
        body.put("nom", nom);
        body.put("description", description);
        body.put("prix", prix);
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

    private record CategoryRecord(String id, String menuId, String nom, int ordre) {
    }
}
