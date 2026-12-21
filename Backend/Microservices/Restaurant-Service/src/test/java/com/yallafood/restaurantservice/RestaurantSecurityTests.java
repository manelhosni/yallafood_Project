package com.yallafood.restaurantservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RestaurantSecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RabbitTemplate rabbitTemplate;

    @Test
    @WithAnonymousUser
    void allowsPublicRestaurantReadsButProtectsRestaurateurManagement() throws Exception {
        mockMvc.perform(get("/restaurants")).andExpect(status().isOk());
        mockMvc.perform(get("/restaurateurs")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "CLIENT")
    void clientCannotCreateRestaurant() throws Exception {
        mockMvc.perform(post("/restaurants")
                        .contentType("application/json")
                        .content("""
                                {"nom":"Chez Yalla","adresse":"Tunis Centre","telephone":"",
                                 "horaireOuverture":"09:00","horaireFermeture":"22:00","idRestaurateur":1}
                                """))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/restaurants/mine")).andExpect(status().isForbidden());
    }
}
