package com.yallafood.commandeservice.config;

import org.springframework.boot.autoconfigure.security.servlet.PathRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    @Order(1)
    SecurityFilterChain h2ConsoleSecurityFilterChain(HttpSecurity http) throws Exception {
        return http
                .securityMatcher(PathRequest.toH2Console())
                .csrf(csrf -> csrf.ignoringRequestMatchers(PathRequest.toH2Console()))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .headers(headers -> headers.frameOptions(frameOptions -> frameOptions.sameOrigin()))
                .build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health/**", "/actuator/info", "/v3/api-docs/**",
                                "/swagger-ui.html", "/swagger-ui/**", "/webjars/**")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/commandes/validation")
                        .hasAnyRole("CLIENT", "RESTAURATEUR", "LIVREUR", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/commandes")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/commandes/client/**")
                        .hasAnyRole("CLIENT", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/commandes/restaurateur")
                        .hasRole("RESTAURATEUR")
                        .requestMatchers(HttpMethod.GET, "/commandes/test")
                        .hasAnyRole("CLIENT", "RESTAURATEUR", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/commandes/*")
                        .hasAnyRole("CLIENT", "RESTAURATEUR", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/commandes")
                        .hasAnyRole("CLIENT", "ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/commandes/*/statut")
                        .hasAnyRole("CLIENT", "RESTAURATEUR", "LIVREUR", "ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/commandes/*")
                        .hasAnyRole("CLIENT", "ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/commandes/*")
                        .hasAnyRole("CLIENT", "ADMIN")
                        .requestMatchers("/commandes/**")
                        .hasAnyRole("CLIENT", "RESTAURATEUR", "ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt ->
                        jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .headers(headers -> headers.frameOptions(frameOptions -> frameOptions.sameOrigin()))
                .build();
    }

    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> realmAccess = jwt.getClaim("realm_access");
            Object roles = realmAccess == null ? null : realmAccess.get("roles");
            if (roles instanceof Collection<?> roleNames) {
                return roleNames.stream()
                        .filter(String.class::isInstance)
                        .map(String.class::cast)
                        .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role))
                        .toList();
            }
            return List.of();
        });
        return converter;
    }
}
