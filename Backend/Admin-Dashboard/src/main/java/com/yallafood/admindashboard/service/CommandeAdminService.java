package com.yallafood.admindashboard.service;

import com.yallafood.admindashboard.dto.CommandeAdminDto;
import com.yallafood.admindashboard.dto.CommandeRequestAdminDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.ResourceAccessException;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class CommandeAdminService {

    private static final Logger LOGGER = LoggerFactory.getLogger(CommandeAdminService.class);
    private static final Set<String> STATUSES = Set.of(
            "EN_ATTENTE", "ACCEPTEE", "EN_PREPARATION",
            "PRETE", "EN_LIVRAISON", "LIVREE", "ANNULEE");
    private static final ParameterizedTypeReference<List<CommandeAdminDto>> ORDER_LIST_TYPE =
            new ParameterizedTypeReference<>() { };

    private final RestClient restClient;
    private final String baseUrl;

    public CommandeAdminService(
            RestClient.Builder restClientBuilder,
            @Value("${commande.service.url:http://localhost:8081}") String commandeServiceUrl,
            OAuth2AuthorizedClientManager authorizedClientManager) {
        this.baseUrl = commandeServiceUrl.replaceAll("/+$", "");
        this.restClient = restClientBuilder
                .baseUrl(baseUrl)
                .requestInterceptor((request, body, execution) -> {
                    Authentication principal = SecurityContextHolder.getContext().getAuthentication();
                    if (principal == null) {
                        throw new IllegalStateException("Aucune session Keycloak pour appeler le Commande-Service.");
                    }
                    OAuth2AuthorizedClient client = authorizedClientManager.authorize(
                            OAuth2AuthorizeRequest.withClientRegistrationId("keycloak-dashboard")
                                    .principal(principal)
                                    .build());
                    if (client == null) {
                        throw new IllegalStateException(
                                "Impossible d'obtenir un jeton Keycloak pour le Commande-Service.");
                    }
                    request.getHeaders().setBearerAuth(client.getAccessToken().getTokenValue());
                    return execution.execute(request, body);
                })
                .build();
    }

    public List<CommandeAdminDto> getOrders() {
        List<CommandeAdminDto> orders = execute("GET", "/commandes", () -> restClient.get()
                .uri("/commandes")
                .retrieve()
                .body(ORDER_LIST_TYPE));
        if (orders == null) {
            throw new IllegalStateException("Le Commande-Service n'a pas renvoyé la liste des commandes.");
        }
        return orders;
    }

    public CommandeAdminDto create(CommandeRequestAdminDto request) {
        CommandeAdminDto created = execute("POST", "/commandes", () -> restClient.post()
                .uri("/commandes")
                .body(request)
                .retrieve()
                .body(CommandeAdminDto.class));
        if (created == null) {
            throw new IllegalStateException("Le Commande-Service n'a pas confirmé la création.");
        }
        return created;
    }

    public CommandeAdminDto update(Long id, CommandeRequestAdminDto request) {
        CommandeAdminDto updated = execute("PUT", "/commandes/" + id, () -> restClient.put()
                .uri("/commandes/{id}", id)
                .body(request)
                .retrieve()
                .body(CommandeAdminDto.class));
        if (updated == null) {
            throw new IllegalStateException("Le Commande-Service n'a pas confirmé la modification.");
        }
        return updated;
    }

    public CommandeAdminDto updateStatus(Long id, String status) {
        if (!STATUSES.contains(status)) {
            throw new IllegalArgumentException("Statut de commande non reconnu.");
        }
        CommandeAdminDto updated = execute("PUT", "/commandes/" + id + "/statut", () -> restClient.put()
                .uri("/commandes/{id}/statut", id)
                .body(Map.of("statut", status))
                .retrieve()
                .body(CommandeAdminDto.class));
        if (updated == null) {
            throw new IllegalStateException("Le Commande-Service n'a pas confirmé le changement de statut.");
        }
        return updated;
    }

    public void delete(Long id) {
        execute("DELETE", "/commandes/" + id, () -> restClient.delete()
                .uri("/commandes/{id}", id)
                .retrieve()
                .toBodilessEntity());
    }

    private <T> T execute(String method, String path, Supplier<T> request) {
        String url = baseUrl + path;
        LOGGER.debug("Commande-Service {} {}", method, url);
        try {
            return request.get();
        } catch (RestClientResponseException exception) {
            LOGGER.error("Commande-Service {} {} -> HTTP {} body={}",
                    method, url, exception.getStatusCode().value(), exception.getResponseBodyAsString());
            throw exception;
        } catch (ResourceAccessException exception) {
            LOGGER.error("Commande-Service {} {} unavailable: {}", method, url, exception.getMessage());
            throw exception;
        }
    }
}
