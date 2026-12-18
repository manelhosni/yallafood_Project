package com.yallafood.apigateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(Customizer.withDefaults())
                .authorizeExchange(exchange -> exchange
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .pathMatchers(
                                "/actuator/health/**", "/actuator/info", "/v3/api-docs/**",
                                "/swagger-ui.html", "/swagger-ui/**", "/webjars/**")
                        .permitAll()
                        .pathMatchers(HttpMethod.GET, "/restaurants/**", "/menus/**").permitAll()
                        .pathMatchers("/restaurateurs/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.POST, "/restaurants/**", "/menus/**")
                        .hasAnyRole("ADMIN", "RESTAURATEUR")
                        .pathMatchers(HttpMethod.PUT, "/restaurants/**", "/menus/**")
                        .hasAnyRole("ADMIN", "RESTAURATEUR")
                        .pathMatchers(HttpMethod.PATCH, "/restaurants/**", "/menus/**")
                        .hasAnyRole("ADMIN", "RESTAURATEUR")
                        .pathMatchers(HttpMethod.DELETE, "/restaurants/**", "/menus/**")
                        .hasAnyRole("ADMIN", "RESTAURATEUR")
                        .pathMatchers(HttpMethod.GET, "/commandes/validation")
                        .hasAnyRole("CLIENT", "RESTAURATEUR", "LIVREUR", "ADMIN")
                        .pathMatchers("/commandes/**")
                        .hasAnyRole("CLIENT", "RESTAURATEUR", "ADMIN")
                        .pathMatchers("/livreurs/**").hasRole("ADMIN")
                        .pathMatchers("/livraisons/**")
                        .hasAnyRole("CLIENT", "RESTAURATEUR", "LIVREUR", "ADMIN")
                        .pathMatchers("/notifications/**")
                        .hasAnyRole("CLIENT", "RESTAURATEUR", "LIVREUR", "ADMIN")
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt ->
                        jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .build();
    }

    private Converter<Jwt, Mono<AbstractAuthenticationToken>> jwtAuthenticationConverter() {
        return jwt -> {
            Collection<GrantedAuthority> authorities = new ArrayList<>();
            Map<String, Object> realmAccess = jwt.getClaim("realm_access");
            Object roles = realmAccess == null ? null : realmAccess.get("roles");
            if (roles instanceof Collection<?> roleNames) {
                for (Object roleName : roleNames) {
                    if (roleName instanceof String role) {
                        authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
                    }
                }
            }
            return Mono.just(new JwtAuthenticationToken(jwt, authorities));
        };
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${frontend.origin:http://localhost:4200}") String frontendOrigin) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(frontendOrigin));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        configuration.setExposedHeaders(List.of("Location"));
        configuration.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
