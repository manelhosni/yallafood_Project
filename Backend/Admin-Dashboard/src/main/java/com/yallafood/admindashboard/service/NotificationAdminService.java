package com.yallafood.admindashboard.service;

import com.yallafood.admindashboard.dto.NotificationAdminDto;
import com.yallafood.admindashboard.dto.NotificationPageAdminDto;
import com.yallafood.admindashboard.dto.NotificationRequestAdminDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;

@Service
public class NotificationAdminService {

    private static final int PAGE_SIZE = 100;
    private final RestClient restClient;

    public NotificationAdminService(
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

    public List<NotificationAdminDto> getAll() {
        List<NotificationAdminDto> notifications = new ArrayList<>();
        int pageNumber = 0;
        while (true) {
            int currentPage = pageNumber;
            NotificationPageAdminDto page = restClient.get()
                    .uri(uriBuilder -> uriBuilder.path("/notifications")
                            .queryParam("role", "ADMIN")
                            .queryParam("page", currentPage)
                            .queryParam("size", PAGE_SIZE)
                            .build())
                    .retrieve()
                    .body(NotificationPageAdminDto.class);
            if (page == null || page.content() == null) {
                throw new IllegalStateException("Le Notification-Service a renvoyé une réponse invalide.");
            }
            notifications.addAll(page.content());
            if (page.last() || pageNumber + 1 >= page.totalPages()) break;
            pageNumber++;
        }
        return notifications;
    }

    public NotificationAdminDto markAsRead(String id) {
        return restClient.put().uri("/notifications/{id}/read", id)
                .retrieve().body(NotificationAdminDto.class);
    }

    public NotificationAdminDto create(NotificationRequestAdminDto request) {
        return restClient.post().uri("/notifications").body(request)
                .retrieve().body(NotificationAdminDto.class);
    }

    public NotificationAdminDto update(String id, NotificationRequestAdminDto request) {
        return restClient.put().uri("/notifications/{id}", id).body(request)
                .retrieve().body(NotificationAdminDto.class);
    }

    public int markAllAsRead() {
        List<NotificationAdminDto> unread = getAll().stream()
                .filter(notification -> !notification.lu())
                .toList();
        unread.forEach(notification -> markAsRead(notification.id()));
        return unread.size();
    }

    public void delete(String id) {
        restClient.delete().uri("/notifications/{id}", id).retrieve().toBodilessEntity();
    }

    public int deleteAll() {
        List<NotificationAdminDto> notifications = getAll();
        notifications.forEach(notification -> delete(notification.id()));
        return notifications.size();
    }
}
