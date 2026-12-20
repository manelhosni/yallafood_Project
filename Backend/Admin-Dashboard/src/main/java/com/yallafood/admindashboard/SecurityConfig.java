package com.yallafood.admindashboard;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.SecurityFilterChain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        OidcUserService oidcUserService = new OidcUserService();
        return http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/css/**", "/img/**", "/js/**", "/webjars/**").permitAll()
                        .anyRequest().hasRole("ADMIN"))
                .oauth2Login(oauth -> oauth
                        .userInfoEndpoint(userInfo -> userInfo.oidcUserService(request -> {
                            OidcUser user = oidcUserService.loadUser(request);
                            Collection<GrantedAuthority> authorities =
                                    new ArrayList<>(user.getAuthorities());
                            Map<String, Object> realmAccess = user.getClaim("realm_access");
                            Object roles = realmAccess == null ? null : realmAccess.get("roles");
                            if (roles instanceof Collection<?> roleNames) {
                                roleNames.stream()
                                        .filter(String.class::isInstance)
                                        .map(String.class::cast)
                                        .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                                        .forEach(authorities::add);
                            }
                            return new DefaultOidcUser(
                                    authorities, user.getIdToken(), user.getUserInfo(), "preferred_username");
                        })))
                .oauth2Client(Customizer.withDefaults())
                .build();
    }
}
