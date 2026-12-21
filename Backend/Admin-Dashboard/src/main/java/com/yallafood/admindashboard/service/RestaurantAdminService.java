package com.yallafood.admindashboard.service;

import com.yallafood.admindashboard.dto.RestaurantForm;
import com.yallafood.admindashboard.dto.RestaurantSummary;
import com.yallafood.admindashboard.dto.RestaurateurForm;
import com.yallafood.admindashboard.dto.RestaurateurOption;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;

@Service
public class RestaurantAdminService {

    private static final ParameterizedTypeReference<List<RestaurantSummary>> RESTAURANTS_TYPE =
            new ParameterizedTypeReference<>() {
            };
    private static final ParameterizedTypeReference<List<RestaurateurOption>> RESTAURATEURS_TYPE =
            new ParameterizedTypeReference<>() {
            };

    private final RestClient restClient;

    public RestaurantAdminService(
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

    public List<RestaurantSummary> getRestaurants() {
        List<RestaurantSummary> restaurants = restClient.get()
                .uri("/restaurants")
                .retrieve()
                .body(RESTAURANTS_TYPE);
        return restaurants == null ? List.of() : restaurants;
    }

    public List<RestaurateurOption> getRestaurateurs() {
        List<RestaurateurOption> restaurateurs = restClient.get()
                .uri("/restaurateurs")
                .retrieve()
                .body(RESTAURATEURS_TYPE);
        return restaurateurs == null ? List.of() : restaurateurs;
    }

    public RestaurateurOption createRestaurateur(RestaurateurForm form) {
        return restClient.post()
                .uri("/restaurateurs")
                .body(form)
                .retrieve()
                .body(RestaurateurOption.class);
    }

    public RestaurantSummary getRestaurant(Integer id) {
        return restClient.get()
                .uri("/restaurants/{id}", id)
                .retrieve()
                .body(RestaurantSummary.class);
    }

    public RestaurantSummary create(RestaurantForm form) {
        return restClient.post()
                .uri("/restaurants")
                .body(form)
                .retrieve()
                .body(RestaurantSummary.class);
    }

    public RestaurantSummary update(Integer id, RestaurantForm form) {
        return restClient.put()
                .uri("/restaurants/{id}", id)
                .body(form)
                .retrieve()
                .body(RestaurantSummary.class);
    }

    public void delete(Integer id) {
        restClient.delete()
                .uri("/restaurants/{id}", id)
                .retrieve()
                .toBodilessEntity();
    }
}
