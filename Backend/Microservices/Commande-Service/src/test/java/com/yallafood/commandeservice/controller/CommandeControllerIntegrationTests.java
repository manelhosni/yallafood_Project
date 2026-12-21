package com.yallafood.commandeservice.controller;

import com.yallafood.commandeservice.client.MenuClient;
import com.yallafood.commandeservice.client.RestaurantClient;
import com.yallafood.commandeservice.dto.MenuResponse;
import com.yallafood.commandeservice.dto.MenuListResponse;
import com.yallafood.commandeservice.dto.PlatResponse;
import com.yallafood.commandeservice.dto.RestaurantResponse;
import com.yallafood.commandeservice.messaging.CommandeEventPublisher;
import com.yallafood.commandeservice.repository.CommandeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doReturn;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.http.MediaType.APPLICATION_JSON;

@SpringBootTest
@AutoConfigureMockMvc
class CommandeControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CommandeRepository commandeRepository;

    @MockBean
    private RestaurantClient restaurantClient;

    @MockBean
    private MenuClient menuClient;

    @MockBean
    private CommandeEventPublisher eventPublisher;

    @BeforeEach
    void setUp() {
        commandeRepository.deleteAll();
        doReturn(new RestaurantResponse(3, "Yalla", "Tunis", null, 2, true))
                .when(restaurantClient).findById(3);
        doReturn(List.of(new RestaurantResponse(3, "Yalla", "Tunis", null, 2, true)))
                .when(restaurantClient).findMyRestaurants();
        when(menuClient.findPlatById("plat-7"))
                .thenReturn(new PlatResponse(
                        "plat-7", "menu-3", null, List.of(), "Plat", null, 10.10, null, 0, true, 5, null));
        when(menuClient.findMenusByRestaurantId(3))
                .thenReturn(new MenuListResponse(
                        "8085",
                        List.of(new MenuResponse.Menu("menu-3", 3, "Menu", null, "ACTIF", null, null, null))));
    }

    @Test
    void createsAndPersistsCommandeAndReturnsServerCalculatedAmount() throws Exception {
        mockMvc.perform(post("/commandes")
                        .with(jwtFor("client-1", "CLIENT"))
                        .contentType(APPLICATION_JSON)
                        .content(commandeJson("client-1", 2, "plat-7", "3.50")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.clientId").value("client-1"))
                .andExpect(jsonPath("$.lignesCommande[0].prix").value(10.10))
                .andExpect(jsonPath("$.lignesCommande[0].sousTotal").value(20.20))
                .andExpect(jsonPath("$.fraisLivraison").value(3.00))
                .andExpect(jsonPath("$.montantTotal").value(23.20))
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"));

        org.junit.jupiter.api.Assertions.assertEquals(1, commandeRepository.count());
    }

    @Test
    void rejectsEmptyLinesAndInvalidQuantity() throws Exception {
        mockMvc.perform(post("/commandes")
                        .with(jwtFor("client-1", "CLIENT"))
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "clientId":"client-1","restaurantId":3,"mode":"LIVRAISON",
                                  "adresseLivraison":"10 rue de Tunis","fraisLivraison":3.50,"lignesCommande":[]
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/commandes")
                        .with(jwtFor("client-1", "CLIENT"))
                        .contentType(APPLICATION_JSON)
                        .content(commandeJson("client-1", 0, "plat-7", "3.50")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void idempotencyKeyReturnsThePersistedCommandeInsteadOfCreatingADuplicate() throws Exception {
        String key = "123e4567-e89b-42d3-a456-426614174000";
        String first = mockMvc.perform(post("/commandes")
                        .with(jwtFor("client-1", "CLIENT"))
                        .header("Idempotency-Key", key)
                        .contentType(APPLICATION_JSON)
                        .content(commandeJson("client-1", 1, "plat-7", "3.00")))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        long firstId = new com.fasterxml.jackson.databind.ObjectMapper().readTree(first).get("id").asLong();

        mockMvc.perform(post("/commandes")
                        .with(jwtFor("client-1", "CLIENT"))
                        .header("Idempotency-Key", key)
                        .contentType(APPLICATION_JSON)
                        .content(commandeJson("client-1", 1, "plat-7", "3.00")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(firstId));

        org.junit.jupiter.api.Assertions.assertEquals(1, commandeRepository.count());
    }

    @Test
    void rejectsUnknownRestaurantAndDish() throws Exception {
        when(restaurantClient.findById(3))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant introuvable"));
        mockMvc.perform(post("/commandes")
                        .with(jwtFor("client-1", "CLIENT"))
                        .contentType(APPLICATION_JSON)
                        .content(commandeJson("client-1", 1, "plat-7", "3.50")))
                .andExpect(status().isNotFound());

        doReturn(new RestaurantResponse(3, "Yalla", "Tunis", null, 2, true))
                .when(restaurantClient).findById(3);
        when(menuClient.findPlatById("missing"))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Plat introuvable"));
        mockMvc.perform(post("/commandes")
                        .with(jwtFor("client-1", "CLIENT"))
                        .contentType(APPLICATION_JSON)
                        .content(commandeJson("client-1", 1, "missing", "3.50")))
                .andExpect(status().isNotFound());
    }

    @Test
    void clientCanOnlyReadOwnOrdersAndCannotReadAllOrders() throws Exception {
        Long id = createCommande();

        mockMvc.perform(get("/commandes/" + id).with(jwtFor("client-1", "CLIENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));
        mockMvc.perform(get("/commandes/" + id).with(jwtFor("other-client", "CLIENT")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/commandes/" + id)
                        .with(jwtFor("restaurateur-1", "RESTAURATEUR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));
        mockMvc.perform(get("/commandes/client/client-1").with(jwtFor("client-1", "CLIENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id));
        mockMvc.perform(get("/commandes/client/other-client").with(jwtFor("client-1", "CLIENT")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/commandes/restaurateur")
                        .with(jwtFor("restaurateur-1", "RESTAURATEUR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id));
        mockMvc.perform(get("/commandes").with(jwtFor("client-1", "CLIENT")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/commandes").with(jwtFor("admin-1", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id));
        mockMvc.perform(get("/commandes/" + id).with(jwtFor("admin-1", "ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void updatesAndDeletesPendingCommande() throws Exception {
        Long id = createCommande();

        mockMvc.perform(put("/commandes/" + id)
                        .with(jwtFor("client-1", "CLIENT"))
                        .contentType(APPLICATION_JSON)
                        .content(commandeJson("client-1", 3, "plat-7", "2.00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.montantTotal").value(33.30));

        mockMvc.perform(delete("/commandes/" + id).with(jwtFor("client-1", "CLIENT")))
                .andExpect(status().isNoContent());
        org.junit.jupiter.api.Assertions.assertEquals(0, commandeRepository.count());
    }

    @Test
    void confirmsOrderAndRejectsIllegalStatusTransition() throws Exception {
        Long id = createCommande();

        mockMvc.perform(put("/commandes/" + id + "/statut")
                        .with(jwtFor("restaurateur-1", "RESTAURATEUR"))
                        .contentType(APPLICATION_JSON)
                        .content("{\"statut\":\"ACCEPTEE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ACCEPTEE"));

        mockMvc.perform(put("/commandes/" + id + "/statut")
                        .with(jwtFor("livreur-1", "LIVREUR"))
                        .contentType(APPLICATION_JSON)
                        .content("{\"statut\":\"LIVREE\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectsClientCreatingOrderForAnotherSubject() throws Exception {
        mockMvc.perform(post("/commandes")
                        .with(jwtFor("client-1", "CLIENT"))
                        .contentType(APPLICATION_JSON)
                        .content(commandeJson("someone-else", 1, "plat-7", "3.50")))
                .andExpect(status().isForbidden());
    }

    @Test
    void exposesOpenApiEndpoints() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/commandes'].post").exists())
                .andExpect(jsonPath("$.paths['/commandes/{id}'].delete").exists())
                .andExpect(jsonPath("$.paths['/commandes/{id}/statut'].put").exists())
                .andExpect(jsonPath("$.paths['/commandes'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/commandes'].post.responses['200']").doesNotExist())
                .andExpect(jsonPath("$.paths['/commandes/{id}'].delete.responses['204']").exists())
                .andExpect(jsonPath("$.paths['/commandes/{id}'].delete.responses['200']").doesNotExist());
    }

    @Test
    void h2ConsolePathsArePublicButBusinessEndpointsStillRequireJwt() throws Exception {
        mockMvc.perform(get("/h2-console"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/h2-console/"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/h2-console/"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/commandes"))
                .andExpect(status().isUnauthorized());
    }

    private Long createCommande() throws Exception {
        String response = mockMvc.perform(post("/commandes")
                        .with(jwtFor("client-1", "CLIENT"))
                        .contentType(APPLICATION_JSON)
                        .content(commandeJson("client-1", 2, "plat-7", "3.50")))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return new com.fasterxml.jackson.databind.ObjectMapper().readTree(response).get("id").asLong();
    }

    private JwtRequestPostProcessor jwtFor(String subject, String role) {
        return jwt().jwt(token -> {
            token.subject(subject).claim("realm_access", Map.of("roles", List.of(role)));
            if (role.equals("RESTAURATEUR")) token.claim("email", "restaurateur@example.test");
        })
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private String commandeJson(String clientId, int quantite, String platId, String frais) {
        return """
                {
                  "clientId":"%s","restaurantId":3,"mode":"LIVRAISON",
                  "adresseLivraison":"10 rue de Tunis","fraisLivraison":%s,
                  "lignesCommande":[{"platId":"%s","quantite":%d}]
                }
                """.formatted(clientId, frais, platId, quantite);
    }
}
