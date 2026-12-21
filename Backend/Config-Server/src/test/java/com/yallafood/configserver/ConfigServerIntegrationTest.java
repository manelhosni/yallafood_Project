package com.yallafood.configserver;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ConfigServerIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void exposesHealthyActuatorEndpoint() {
        ResponseEntity<JsonNode> response = restTemplate.getForEntity("/actuator/health", JsonNode.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().path("status").asText()).isEqualTo("UP");
    }

    @Test
    void servesConfigurationsForEveryImplementedApplication() {
        Map<String, String> applications = Map.of(
                "API-GATEWAY", "8087",
                "EUREKA-SERVER", "8761",
                "COMMANDE-SERVICE", "8081",
                "NOTIFICATION-SERVICE", "8086",
                "MENU-SERVICE", "8085",
                "RESTAURANT-SERVICE", "8082",
                "livraison-service", "8084",
                "ADMIN-DASHBOARD", "8090"
        );

        applications.forEach((application, port) -> {
            ResponseEntity<JsonNode> response = restTemplate.getForEntity(
                    "/{application}/default", JsonNode.class, application);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
            JsonNode environment = response.getBody();
            assertThat(environment).isNotNull();
            assertThat(environment.path("name").asText()).isEqualTo(application);
            assertThat(environment.path("propertySources").findValues("server.port"))
                    .anySatisfy(source -> assertThat(source.asText()).contains(port));
        });
    }
}
