package com.yallafood.restaurantservice;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "ADMIN")
class RestaurantCrudIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private RabbitTemplate rabbitTemplate;

    @Test
    void crudEndpointsPersistRestaurantsAndRestaurateurs() throws Exception {
        int restaurateurId = create("/restaurateurs",
                """
                {"nom":"Ben Ali","prenom":"Maryem","email":"maryem@example.com","telephone":""}
                """);
        mockMvc.perform(get("/restaurateurs/{id}", restaurateurId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Ben Ali"));
        mockMvc.perform(put("/restaurateurs/{id}", restaurateurId)
                        .contentType("application/json")
                        .content("""
                                {"nom":"Ben Ali","prenom":"Maryem","email":"maryem@example.com","telephone":"87654321"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.telephone").value("87654321"));

        int restaurantId = create("/restaurants",
                """
                {"nom":"Chez Maryem","adresse":"Tunis","telephone":"12345678",
                 "horaireOuverture":"00:00","horaireFermeture":"23:59","idRestaurateur":%d}
                """.formatted(restaurateurId));
        mockMvc.perform(get("/restaurants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idRestaurateur").value(restaurateurId))
                .andExpect(jsonPath("$[0].horaireOuverture").value("00:00:00"))
                .andExpect(jsonPath("$[0].horaireFermeture").value("23:59:00"))
                .andExpect(jsonPath("$[0].disponible").isBoolean());
        mockMvc.perform(get("/restaurants/mine")
                        .with(jwt().jwt(token -> token.claim("email", "maryem@example.com"))
                                .authorities(new SimpleGrantedAuthority("ROLE_RESTAURATEUR"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(restaurantId));
        mockMvc.perform(put("/restaurants/{id}", restaurantId)
                        .contentType("application/json")
                        .content("""
                                {"nom":"Chez Maryem 2","adresse":"Sfax Centre","telephone":"12345678",
                                 "horaireOuverture":"09:00","horaireFermeture":"22:00","idRestaurateur":%d}
                                """.formatted(restaurateurId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Chez Maryem 2"))
                .andExpect(jsonPath("$.horaireOuverture").value("09:00:00"));
        mockMvc.perform(get("/restaurants/{id}", restaurantId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.horaireOuverture").value("09:00:00"))
                .andExpect(jsonPath("$.horaireFermeture").value("22:00:00"));

        mockMvc.perform(delete("/restaurants/{id}", restaurantId)).andExpect(status().isNoContent());
        mockMvc.perform(delete("/restaurateurs/{id}", restaurateurId)).andExpect(status().isNoContent());
    }

    private int create(String path, String jsonTemplate) throws Exception {
        MvcResult result = mockMvc.perform(post(path)
                        .contentType("application/json")
                        .content(jsonTemplate))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        return response.get("id").asInt();
    }
}
