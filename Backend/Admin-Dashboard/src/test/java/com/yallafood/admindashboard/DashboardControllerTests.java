package com.yallafood.admindashboard;

import com.yallafood.admindashboard.dto.RestaurantSummary;
import com.yallafood.admindashboard.dto.RestaurantForm;
import com.yallafood.admindashboard.dto.RestaurateurForm;
import com.yallafood.admindashboard.dto.RestaurateurOption;
import com.yallafood.admindashboard.dto.CategorieAdminDto;
import com.yallafood.admindashboard.dto.MenuAdminDto;
import com.yallafood.admindashboard.dto.MenuAdminView;
import com.yallafood.admindashboard.dto.PlatAdminDto;
import com.yallafood.admindashboard.dto.CommandeAdminDto;
import com.yallafood.admindashboard.dto.CommandeRequestAdminDto;
import com.yallafood.admindashboard.dto.LigneCommandeAdminDto;
import com.yallafood.admindashboard.dto.NotificationAdminDto;
import com.yallafood.admindashboard.dto.NotificationRequestAdminDto;
import com.yallafood.admindashboard.service.RestaurantAdminService;
import com.yallafood.admindashboard.service.MenuAdminService;
import com.yallafood.admindashboard.service.CommandeAdminService;
import com.yallafood.admindashboard.service.NotificationAdminService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockMultipartFile;

import java.time.LocalTime;
import java.time.Instant;
import java.math.BigDecimal;
import java.util.List;
import org.mockito.ArgumentCaptor;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.context.support.WithAnonymousUser;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(username = "admin", roles = "ADMIN")
class DashboardControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RestaurantAdminService restaurantService;

    @MockBean
    private MenuAdminService menuAdminService;

    @MockBean
    private CommandeAdminService commandeAdminService;

    @MockBean
    private NotificationAdminService notificationAdminService;

    @BeforeEach
    void givenEmptyOrderAndNotificationLists() {
        when(commandeAdminService.getOrders()).thenReturn(List.of());
        when(notificationAdminService.getAll()).thenReturn(List.of());
        when(restaurantService.getRestaurants()).thenReturn(List.of());
        when(menuAdminService.getMenus(null, null, null)).thenReturn(List.of());
    }

    @Test
    void dashboardPageRendersAdminOverview() throws Exception {
        givenRestaurantData();
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("État des services")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Restaurant")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Chez Yalla")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Gestion des restaurateurs")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"_csrf\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/menus\"")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Catégories associées"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Gestion des menus et des plats"))))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("maryem@example.com")));
    }

    @Test
    void showsMenuManagementToggleWithoutLoadingMenuDetails() throws Exception {
        givenRestaurantData();
        when(menuAdminService.getCategories()).thenReturn(List.of(new CategorieAdminDto(
                "category-1", null, "Entrées", 0, List.of())));
        when(menuAdminService.getMenus(null, null, null)).thenReturn(List.of(
                new MenuAdminDto("menu-1", 1, "Menu tunisien", "Plats maison", "ACTIF", null,
                        "/menus/menu-1/image")));

        mockMvc.perform(get("/menus"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Menus & plats")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("LE CATALOGUE EN DIRECT")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Votre carte, vivante et appétissante.")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("🥘")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Menu tunisien")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Image du menu Menu tunisien")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Entrées")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Gérer catégories et plats")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "data-details-url=\"/menus/menu-1/details\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("menus-experience.js")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Ajouter un plat"))));
        org.mockito.Mockito.verify(menuAdminService, org.mockito.Mockito.never())
                .getMenuDetails("menu-1");
    }

    @Test
    void rendersMenuDetailsFragmentForAsyncExpansion() throws Exception {
        when(menuAdminService.getCategories()).thenReturn(List.of(new CategorieAdminDto(
                "category-1", null, "Entrées", 0, List.of())));
        when(menuAdminService.getMenuDetails("menu-1")).thenReturn(new MenuAdminView(
                new MenuAdminDto("menu-1", 1, "Menu tunisien", null, "ACTIF", null),
                List.of(new CategorieAdminDto(
                        "category-1", null, "Entrées", 0,
                        List.of(new PlatAdminDto(
                                "dish-1", "category-1", "Brik", "Brik à l'œuf", 4.5,
                                "/menus/plats/dish-1/image", true, 10, "gluten"))))));

        mockMvc.perform(get("/menus/menu-1/details"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("class=\"menu-details\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Brik")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Ajouter un plat")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("value=\"category-1\"")));

        verify(menuAdminService).getMenuDetails("menu-1");
    }

    @Test
    void allowsAddingDishToMenuBeforeAnyCategoryHasBeenUsed() throws Exception {
        when(menuAdminService.getCategories()).thenReturn(List.of(new CategorieAdminDto(
                "category-1", null, "Entrées", 0, List.of())));
        when(menuAdminService.getMenuDetails("menu-1")).thenReturn(new MenuAdminView(
                new MenuAdminDto("menu-1", 1, "Menu tunisien", null, "ACTIF", null),
                List.of()));

        mockMvc.perform(get("/menus/menu-1/details"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Ajouter un plat")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Catégories du plat")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("value=\"category-1\"")));
    }

    @Test
    void createsDishWithoutImageFromAdminForm() throws Exception {
        mockMvc.perform(post("/menus/menu-1/plats")
                        .with(csrf())
                        .param("categorieIds", "category-1")
                        .param("nom", "Brik")
                        .param("prix", "4.5")
                        .param("disponible", "true")
                        .param("tempsPreparation", "10"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/menus?selectedMenuId=menu-1#menu-menu-1"));

        verify(menuAdminService).createPlat(
                "menu-1", List.of("category-1"), "Brik", null, 4.5, true, 10, null, 0);
    }

    @Test
    void createsDishWithImageFromAdminForm() throws Exception {
        MockMultipartFile image = new MockMultipartFile(
                "image", "brik.png", "image/png", new byte[] {1, 2, 3});
        when(menuAdminService.createPlat(
                "menu-1", List.of("category-1"), "Brik", null, 4.5, true, 10, null, 0))
                .thenReturn("dish-1");

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .multipart("/menus/menu-1/plats")
                        .file(image)
                        .with(csrf())
                        .param("categorieIds", "category-1")
                        .param("nom", "Brik")
                        .param("prix", "4.5")
                        .param("disponible", "true")
                        .param("tempsPreparation", "10"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/menus?selectedMenuId=menu-1#menu-menu-1"));

        verify(menuAdminService).uploadPlatImage("dish-1", image);
    }

    @Test
    void createsMenuWithImageFromAdminForm() throws Exception {
        MockMultipartFile image = new MockMultipartFile(
                "image", "menu.png", "image/png", new byte[] {1, 2, 3});
        when(menuAdminService.createMenu(1, "Menu du jour", "Plats de saison", "BROUILLON", 0))
                .thenReturn("menu-1");

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .multipart("/menus/create")
                        .file(image)
                        .with(csrf())
                        .param("restaurantId", "1")
                        .param("nom", "Menu du jour")
                        .param("description", "Plats de saison")
                        .param("statut", "BROUILLON"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/menus"));

        verify(menuAdminService).uploadMenuImage("menu-1", image);
    }

    @Test
    void updatesDishWithoutImageFromAdminForm() throws Exception {
        mockMvc.perform(post("/menus/menu-1/plats/dish-1/update")
                        .with(csrf())
                        .param("categorieIds", "category-1")
                        .param("nom", "Brik")
                        .param("prix", "4.5")
                        .param("disponible", "true")
                        .param("tempsPreparation", "10"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/menus?selectedMenuId=menu-1#menu-menu-1"));

        verify(menuAdminService).updatePlat(
                org.mockito.ArgumentMatchers.eq("menu-1"),
                org.mockito.ArgumentMatchers.eq("dish-1"),
                org.mockito.ArgumentMatchers.eq(List.of("category-1")),
                org.mockito.ArgumentMatchers.eq("Brik"),
                org.mockito.ArgumentMatchers.isNull(),
                org.mockito.ArgumentMatchers.eq(4.5),
                org.mockito.ArgumentMatchers.eq(true),
                org.mockito.ArgumentMatchers.eq(10),
                org.mockito.ArgumentMatchers.isNull(),
                org.mockito.ArgumentMatchers.eq(0));
    }

    @Test
    void removesDishImageWhenRequestedFromAdminForm() throws Exception {
        mockMvc.perform(post("/menus/menu-1/plats/dish-1/update")
                        .with(csrf())
                        .param("categorieIds", "category-1")
                        .param("nom", "Brik")
                        .param("prix", "4.5")
                        .param("disponible", "true")
                        .param("tempsPreparation", "10")
                        .param("removeImage", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/menus?selectedMenuId=menu-1#menu-menu-1"));

        verify(menuAdminService).deletePlatImage("dish-1");
    }

    @Test
    void removesMenuImageWhenRequestedFromAdminForm() throws Exception {
        mockMvc.perform(post("/menus/menu-1/update")
                        .with(csrf())
                        .param("restaurantId", "1")
                        .param("nom", "Menu du jour")
                        .param("statut", "ACTIF")
                        .param("removeImage", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/menus?selectedMenuId=menu-1#menu-menu-1"));

        verify(menuAdminService).deleteMenuImage("menu-1");
    }

    @Test
    @WithAnonymousUser
    void redirectsAnonymousVisitorsToKeycloak() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void dashboardStylesAreServed() throws Exception {
        mockMvc.perform(get("/css/dashboard.css"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("#3a0d0d")));
    }

    @Test
    @WithAnonymousUser
    void menuInteractionsScriptIsPubliclyAvailable() throws Exception {
        mockMvc.perform(get("/js/menus-experience.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("data-menu-details")));
    }

    @Test
    void createsRestaurantFromAdminForm() throws Exception {
        givenRestaurantData();
        when(restaurantService.create(any())).thenReturn(
                new RestaurantSummary(2, "Chez Maryem", "Tunis", "123",
                        LocalTime.of(9, 0), LocalTime.of(22, 0), 1, true));

        mockMvc.perform(post("/restaurants").with(csrf())
                        .param("nom", "Chez Maryem")
                        .param("adresse", "Tunis")
                        .param("telephone", "123")
                        .param("horaireOuverture", "09:00")
                        .param("horaireFermeture", "22:00")
                        .param("idRestaurateur", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/#restaurants"));

        verify(restaurantService).create(any());
    }

    @Test
    void createsMenuFromDashboardForm() throws Exception {
        mockMvc.perform(post("/menus/create").with(csrf())
                        .param("restaurantId", "1")
                        .param("nom", "Menu du jour")
                        .param("description", "Plats de saison")
                        .param("statut", "BROUILLON"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/menus"));

        verify(menuAdminService).createMenu(1, "Menu du jour", "Plats de saison", "BROUILLON", 0);
    }

    @Test
    void createsCategoryFromStandaloneCatalog() throws Exception {
        mockMvc.perform(post("/categories").with(csrf())
                        .param("nom", "Entrées")
                        .param("ordre", "0"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/menus"));

        verify(menuAdminService).createCategorie("Entrées", 0);
    }

    @Test
    void getRestaurantsRedirectsToDashboardSection() throws Exception {
        mockMvc.perform(get("/restaurants"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/#restaurants"));
    }

    @Test
    void createsRestaurateurFromAdminForm() throws Exception {
        givenRestaurantData();
        when(restaurantService.createRestaurateur(any())).thenReturn(
                new RestaurateurOption(2, "Trabelsi", "Amira", "amira@example.com", "123"));

        mockMvc.perform(post("/restaurateurs").with(csrf())
                        .param("nom", "Trabelsi")
                        .param("prenom", "Amira")
                        .param("email", "amira@example.com")
                        .param("telephone", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/#restaurateurs"));

        verify(restaurantService).createRestaurateur(any(RestaurateurForm.class));
    }

    @Test
    void validatesRequiredRestaurateurFields() throws Exception {
        givenRestaurantData();

        mockMvc.perform(post("/restaurateurs").with(csrf())
                        .param("nom", "")
                        .param("prenom", "")
                        .param("email", "invalid-email"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Le nom est obligatoire.")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Le prénom est obligatoire.")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("adresse e-mail valide.")));
    }

    @Test
    void validatesRestaurateurNameAndPhoneFormats() throws Exception {
        givenRestaurantData();

        mockMvc.perform(post("/restaurateurs").with(csrf())
                        .param("nom", "A1")
                        .param("prenom", "Maryem")
                        .param("email", "maryem@example.com")
                        .param("telephone", "12AB"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Le nom ne peut contenir que des lettres")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Le téléphone doit contenir entre 3 et 30 caractères")));
    }

    @Test
    void validatesRequiredRestaurantFields() throws Exception {
        givenRestaurantData();

        mockMvc.perform(post("/restaurants").with(csrf())
                        .param("nom", "")
                        .param("adresse", "")
                        .param("horaireOuverture", "09:00")
                        .param("horaireFermeture", "22:00")
                        .param("idRestaurateur", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Le nom est obligatoire.")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("adresse est obligatoire.")));
    }

    @Test
    void validatesRestaurantLengthPhoneAndRestaurateurSelection() throws Exception {
        givenRestaurantData();

        mockMvc.perform(post("/restaurants").with(csrf())
                        .param("nom", "X")
                        .param("adresse", "Rue")
                        .param("telephone", "12AB")
                        .param("horaireOuverture", "09:00")
                        .param("horaireFermeture", "22:00")
                        .param("idRestaurateur", "-1"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("entre 2 et 150 caractères")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("entre 5 et 255 caractères")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Le téléphone doit contenir entre 3 et 30 caractères")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("restaurateur sélectionné est invalide")));
    }

    @Test
    void editsAndDeletesRestaurantFromDashboard() throws Exception {
        givenRestaurantData();
        when(restaurantService.getRestaurant(1))
                .thenReturn(new RestaurantSummary(1, "Chez Yalla", "Tunis", "123",
                        LocalTime.of(9, 0), LocalTime.of(22, 0), 1, true));
        when(restaurantService.update(org.mockito.ArgumentMatchers.eq(1), any()))
                .thenReturn(new RestaurantSummary(1, "Chez Yalla Modifié", "Sfax", "123",
                        LocalTime.of(9, 0), LocalTime.of(22, 0), 1, true));

        mockMvc.perform(get("/restaurants/1/edit"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Modifier le restaurant #1")));

        mockMvc.perform(post("/restaurants/1").with(csrf())
                        .param("nom", "Chez Yalla Modifié")
                        .param("adresse", "Sfax Centre")
                        .param("telephone", "123")
                        .param("horaireOuverture", "10:30")
                        .param("horaireFermeture", "23:15")
                        .param("idRestaurateur", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/#restaurants"));

        mockMvc.perform(post("/restaurants/1/delete").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/#restaurants"));

        ArgumentCaptor<RestaurantForm> formCaptor = forClass(RestaurantForm.class);
        verify(restaurantService).update(org.mockito.ArgumentMatchers.eq(1), formCaptor.capture());
        org.junit.jupiter.api.Assertions.assertEquals(
                LocalTime.of(10, 30), formCaptor.getValue().getHoraireOuverture());
        org.junit.jupiter.api.Assertions.assertEquals(
                LocalTime.of(23, 15), formCaptor.getValue().getHoraireFermeture());
        verify(restaurantService).delete(1);
    }

    @Test
    void rendersRealOrdersAndUsesPendingCountInSidebar() throws Exception {
        when(commandeAdminService.getOrders()).thenReturn(List.of(
                new CommandeAdminDto(
                        42L, "client-123", 7, "LIVRAISON", "Tunis", new BigDecimal("3.000"),
                        List.of(new LigneCommandeAdminDto(
                                1L, "dish-1", 2, new BigDecimal("10.000"), new BigDecimal("20.000"))),
                        new BigDecimal("23.000"), Instant.parse("2026-12-20T12:30:00Z"), "EN_ATTENTE")));

        mockMvc.perform(get("/commandes"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Gestion des commandes")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("SUIVI EN DIRECT")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "Vos commandes, suivies en temps réel.")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("🛵")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Client #client-123")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Restaurant #7")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Changer le statut")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "data-order-delete-modal")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "Supprimer la commande ?")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "Êtes-vous sûr de vouloir supprimer cette commande ? Cette action est irréversible.")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Oui, supprimer")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("return confirm("))))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("#42")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("class=\"nav-count\">1</span>")));
    }

    @Test
    void rendersOrderCreateFormWithLiveRestaurantAndMenuOptions() throws Exception {
        when(restaurantService.getRestaurants()).thenReturn(List.of(
                new RestaurantSummary(7, "Chez Yalla", "Tunis", "123",
                        LocalTime.of(9, 0), LocalTime.of(22, 0), 1, true)));
        when(menuAdminService.getMenus(null, null, null)).thenReturn(List.of(
                new MenuAdminDto("menu-1", 7, "Menu du jour", null, "ACTIF", null)));
        when(menuAdminService.getMenuDetails("menu-1")).thenReturn(new MenuAdminView(
                new MenuAdminDto("menu-1", 7, "Menu du jour", null, "ACTIF", null),
                List.of(new CategorieAdminDto(
                        "category-1", null, "Plats", 0,
                        List.of(new PlatAdminDto(
                                "dish-1", "category-1", "Brik", "Brik à l'œuf", 4.5,
                                null, true, 10, null))))));

        mockMvc.perform(get("/commandes").param("nouveau", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Nouvelle commande")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Chez Yalla")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Brik")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"order-line-template\"")));
    }

    @Test
    void rendersUniqueOrderTrackingAndReadOnlyNotifications() throws Exception {
        when(notificationAdminService.getAll()).thenReturn(List.of(
                new NotificationAdminDto(
                        "55", null, "SUIVI_ADMIN", "Suivi de commande",
                        "Commande #42 : ACCEPTEE.", "42",
                        Instant.parse("2026-12-20T12:30:00Z"), false, "NON_LU", "ACCEPTED",
                        Instant.parse("2026-12-20T12:30:00Z"))));
        when(commandeAdminService.getOrders()).thenReturn(List.of(
                new CommandeAdminDto(
                        42L, "client-123", 7, "LIVRAISON", "Tunis", new BigDecimal("3.000"),
                        List.of(), new BigDecimal("13.000"),
                        Instant.parse("2026-12-20T12:30:00Z"), "ACCEPTEE")));

        mockMvc.perform(get("/notifications"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Commandes suivies")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("SUIVI AUTOMATIQUE DES COMMANDES")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "Chaque commande, suivie au fil du parcours.")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("🔔")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("#42")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("client-123")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Restaurant #7")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Acceptée")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Créer la notification"))));
    }

    @Test
    void notificationPageDoesNotExposeManualCreationOrMutationActions() throws Exception {
        mockMvc.perform(get("/notifications").param("nouveau", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Nouvelle notification"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Destinataire (identifiant client)"))))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"statut\"")));
    }

    @Test
    void createsOrderFromAdminForm() throws Exception {
        mockMvc.perform(post("/commandes").with(csrf())
                        .param("clientId", "client-123")
                        .param("restaurantId", "7")
                        .param("mode", "LIVRAISON")
                        .param("adresseLivraison", "Rue de Tunis")
                        .param("lignesCommande[0].platId", "dish-1")
                        .param("lignesCommande[0].quantite", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/commandes"));

        ArgumentCaptor<CommandeRequestAdminDto> request = forClass(CommandeRequestAdminDto.class);
        verify(commandeAdminService).create(request.capture());
        org.junit.jupiter.api.Assertions.assertEquals("client-123", request.getValue().clientId());
        org.junit.jupiter.api.Assertions.assertEquals(7, request.getValue().restaurantId());
        org.junit.jupiter.api.Assertions.assertEquals("3.00", request.getValue().fraisLivraison().toPlainString());
        org.junit.jupiter.api.Assertions.assertEquals("dish-1",
                request.getValue().lignesCommande().get(0).platId());
    }

    @Test
    void updatesOrderDetailsFromAdminForm() throws Exception {
        when(commandeAdminService.getOrders()).thenReturn(List.of(
                new CommandeAdminDto(
                        42L, "client-123", 7, "LIVRAISON", "Rue actuelle", new BigDecimal("3.000"),
                        List.of(new LigneCommandeAdminDto(
                                1L, "dish-1", 1, new BigDecimal("10.000"), new BigDecimal("10.000"))),
                        new BigDecimal("13.000"), Instant.parse("2026-12-20T12:30:00Z"), "EN_ATTENTE")));

        mockMvc.perform(post("/commandes/42/modifier").with(csrf())
                        .param("clientId", "client-123")
                        .param("restaurantId", "7")
                        .param("mode", "LIVRAISON")
                        .param("adresseLivraison", "Nouvelle adresse")
                        .param("statut", "EN_ATTENTE")
                        .param("lignesCommande[0].platId", "dish-1")
                        .param("lignesCommande[0].quantite", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/commandes"));

        verify(commandeAdminService).update(
                org.mockito.ArgumentMatchers.eq(42L), any(CommandeRequestAdminDto.class));
    }

    @Test
    void manualNotificationCreationEndpointIsNotExposed() throws Exception {
        mockMvc.perform(post("/notifications").with(csrf())
                        .param("userId", "client-123")
                        .param("type", "COMMANDE_CONFIRMEE")
                        .param("titre", "Commande confirmée")
                        .param("message", "Votre commande est acceptée.")
                        .param("referenceId", "42"))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void manualNotificationUpdateEndpointIsNotExposed() throws Exception {
        mockMvc.perform(post("/notifications/55/update").with(csrf())
                        .param("userId", "client-123")
                        .param("type", "COMMANDE_CONFIRMEE")
                        .param("titre", "Commande prête")
                        .param("message", "Votre commande est prête.")
                        .param("referenceId", "42"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deletesOrderFromAdminAction() throws Exception {
        mockMvc.perform(post("/commandes/42/delete").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/commandes"));

        verify(commandeAdminService).delete(42L);
    }

    @Test
    void postsStatusChangeToTheOrderService() throws Exception {
        mockMvc.perform(post("/commandes/42/statut").with(csrf())
                        .param("statut", "ACCEPTEE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/commandes"));

        verify(commandeAdminService).updateStatus(42L, "ACCEPTEE");
    }

    @Test
    void rendersOrdersUnavailableStateWithoutFailingThePage() throws Exception {
        when(commandeAdminService.getOrders()).thenThrow(
                new org.springframework.web.client.ResourceAccessException("gateway offline"));

        mockMvc.perform(get("/commandes"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Commande-Service.")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("Aucune commande pour le moment."))));
    }

    private void givenRestaurantData() {
        when(menuAdminService.getMenus(null, null, null)).thenReturn(List.of());
        when(restaurantService.getRestaurants()).thenReturn(
                List.of(new RestaurantSummary(1, "Chez Yalla", "Tunis", "123",
                        LocalTime.of(9, 0), LocalTime.of(22, 0), 1, true)));
        when(restaurantService.getRestaurateurs()).thenReturn(
                List.of(new RestaurateurOption(1, "Ben Ali", "Maryem", "maryem@example.com", null)));
    }
}
