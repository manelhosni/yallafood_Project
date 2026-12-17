package com.yallafood.notificationservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfiguration {

    @Bean
    public OpenAPI notificationOpenApi(
            @Value("${api.gateway-url:http://localhost:8087}") String gatewayUrl) {
        return new OpenAPI().servers(List.of(new Server()
                .url(gatewayUrl)
                .description("API Gateway")));
    }
}
