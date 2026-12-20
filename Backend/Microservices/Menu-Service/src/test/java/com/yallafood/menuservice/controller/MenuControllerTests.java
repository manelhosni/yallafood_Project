package com.yallafood.menuservice.controller;

import com.yallafood.menuservice.client.RestaurantClient;
import com.yallafood.menuservice.dto.MenuRequest;
import com.yallafood.menuservice.dto.CategorieRequest;
import com.yallafood.menuservice.dto.PlatRequest;
import com.yallafood.menuservice.dto.RestaurantResponse;
import com.yallafood.menuservice.entity.Categorie;
import com.yallafood.menuservice.entity.Menu;
import com.yallafood.menuservice.entity.Plat;
import com.yallafood.menuservice.entity.StatutMenu;
import com.yallafood.menuservice.messaging.MenuEventPublisher;
import com.yallafood.menuservice.repository.CategorieRepository;
import com.yallafood.menuservice.repository.MenuRepository;
import com.yallafood.menuservice.repository.PlatRepository;
import com.yallafood.menuservice.service.PlatImageStorageService;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MenuControllerTests {

    private MenuRepository menuRepository;
    private CategorieRepository categorieRepository;
    private PlatRepository platRepository;
    private RestaurantClient restaurantClient;
    private MenuEventPublisher eventPublisher;
    private PlatImageStorageService platImageStorageService;
    private MenuController controller;

    @BeforeEach
    void setUp() {
        menuRepository = mock(MenuRepository.class);
        categorieRepository = mock(CategorieRepository.class);
        platRepository = mock(PlatRepository.class);
        restaurantClient = mock(RestaurantClient.class);
        eventPublisher = mock(MenuEventPublisher.class);
        platImageStorageService = mock(PlatImageStorageService.class);
        controller = new MenuController(
                menuRepository, categorieRepository, platRepository,
                restaurantClient, eventPublisher, platImageStorageService);
    }

    @Test
    void createsMenuAfterVerifyingRestaurant() {
        Menu savedMenu = new Menu(1, "Menu du jour", "Description", StatutMenu.BROUILLON);
        savedMenu.setId("menu-1");
        when(restaurantClient.findById(1))
                .thenReturn(new RestaurantResponse(1, "Chez Yalla", "Tunis", "123", 1));
        when(menuRepository.save(any(Menu.class))).thenReturn(savedMenu);

        Menu result = controller.createMenu(
                new MenuRequest(1, "Menu du jour", "Description", null));

        assertEquals("menu-1", result.getId());
        assertEquals(StatutMenu.BROUILLON, result.getStatut());
        verify(restaurantClient).findById(1);
        verify(menuRepository).save(any(Menu.class));
    }

    @Test
    void createsStandaloneCategory() {
        when(categorieRepository.save(any(Categorie.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Categorie created = controller.createCategorie(new CategorieRequest("Entrées", 0));

        assertEquals("Entrées", created.getNom());
        assertNull(created.getMenuId());
    }

    @Test
    void includesCategoriesAssignedToDishesInMenuResponse() {
        Menu menu = new Menu(1, "Menu du jour", null, StatutMenu.ACTIF);
        menu.setId("menu-1");
        Categorie categorie = new Categorie("Entrées", 0);
        categorie.setId("category-1");
        Plat dish = new Plat("menu-1", List.of("category-1"),
                "Brik", null, 4.5, null, true, 10, "gluten");
        dish.setId("dish-1");
        when(menuRepository.findById("menu-1")).thenReturn(Optional.of(menu));
        when(categorieRepository.findById("category-1")).thenReturn(Optional.of(categorie));

        when(platRepository.findByMenuId("menu-1")).thenReturn(List.of(dish));
        Map<String, Object> response = controller.getMenuComplet("menu-1");
        var completeMenu = (com.yallafood.menuservice.dto.MenuCompleteResponse) response.get("menu");

        assertEquals(1, completeMenu.categories().size());
        assertEquals("category-1", completeMenu.categories().get(0).categorie().getId());
        assertEquals("dish-1", completeMenu.categories().get(0).plats().get(0).getId());
    }

    @Test
    void refusesToDeleteCategoryWhileItIsAssociated() {
        Categorie categorie = new Categorie("Entrées", 0);
        categorie.setId("category-1");
        when(categorieRepository.findById("category-1")).thenReturn(Optional.of(categorie));
        Plat dish = new Plat("menu-1", List.of("category-1"),
                "Brik", null, 4.5, null, true, 10, "gluten");
        when(platRepository.findByCategorieIdsContaining("category-1")).thenReturn(List.of(dish));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> controller.deleteCategorie("category-1"));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(categorieRepository, org.mockito.Mockito.never()).delete(categorie);
    }

    @Test
    void readsMenuAndEnrichesItWithRestaurant() {
        Menu menu = new Menu(1, "Menu du jour", "Description", StatutMenu.ACTIF);
        menu.setId("menu-1");
        menu.setImageUrl("/menus/menu-1/image");
        when(menuRepository.findById("menu-1")).thenReturn(Optional.of(menu));
        when(restaurantClient.findById(1))
                .thenReturn(new RestaurantResponse(1, "Chez Yalla", "Tunis", "123", 1));

        Map<String, Object> response = controller.getMenuById("menu-1");
        var menuResponse = (com.yallafood.menuservice.dto.MenuResponse) response.get("menu");

        assertEquals("Chez Yalla", menuResponse.restaurant().nom());
        assertEquals("/menus/menu-1/image", menuResponse.imageUrl());
        verify(restaurantClient).findById(1);
        verify(eventPublisher).publishViewed("menu-1");
    }

    @Test
    void uploadsMenuImageAndPublishesItsImageUrl() {
        Menu menu = new Menu(1, "Menu du jour", null, StatutMenu.ACTIF);
        menu.setId("menu-1");
        when(menuRepository.findById("menu-1")).thenReturn(Optional.of(menu));
        when(menuRepository.save(any(Menu.class))).thenAnswer(invocation -> invocation.getArgument(0));
        MockMultipartFile image = new MockMultipartFile(
                "image", "menu.png", "image/png", new byte[] {1, 2, 3});

        Menu updated = controller.uploadMenuImage("menu-1", image);

        assertEquals("/menus/menu-1/image", updated.getImageUrl());
        verify(platImageStorageService).replaceMenu("menu-1", image);
        verify(menuRepository).save(menu);
    }

    @Test
    void deletesMenuImageFromStorageAndClearsItsUrl() {
        Menu menu = new Menu(1, "Menu du jour", null, StatutMenu.ACTIF);
        menu.setId("menu-1");
        menu.setImageUrl("/menus/menu-1/image");
        when(menuRepository.findById("menu-1")).thenReturn(Optional.of(menu));

        controller.deleteMenuImage("menu-1");

        assertNull(menu.getImageUrl());
        verify(platImageStorageService).deleteMenu("menu-1");
        verify(menuRepository).save(menu);
    }

    @Test
    void uploadsDishImageAndPublishesItsImageUrl() {
        Plat dish = new Plat("menu-1", List.of("category-1"),
                "Brik", null, 4.5, null, true, 10, "gluten");
        dish.setId("dish-1");
        when(platRepository.findById("dish-1")).thenReturn(Optional.of(dish));
        when(platRepository.save(any(Plat.class))).thenAnswer(invocation -> invocation.getArgument(0));
        MockMultipartFile image = new MockMultipartFile(
                "image", "brik.png", "image/png", new byte[] {1, 2, 3});

        Plat updated = controller.uploadPlatImage("dish-1", image);

        assertEquals("/menus/plats/dish-1/image", updated.getImageUrl());
        verify(platImageStorageService).replace("dish-1", image);
        verify(platRepository).save(dish);
    }

    @Test
    void deletesDishImageFromStorageAndClearsItsUrl() {
        Plat dish = new Plat("menu-1", List.of("category-1"),
                "Brik", null, 4.5, "/menus/plats/dish-1/image", true, 10, "gluten");
        dish.setId("dish-1");
        when(platRepository.findById("dish-1")).thenReturn(Optional.of(dish));

        controller.deletePlatImage("dish-1");

        assertNull(dish.getImageUrl());
        verify(platImageStorageService).delete("dish-1");
        verify(platRepository).save(dish);
    }

    @Test
    void deletingUnknownMenuReturnsNotFound() {
        when(menuRepository.findById("unknown")).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> controller.deleteMenu("unknown"));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void updatingDishWithoutImageUrlPreservesItsStoredImage() {
        Plat plat = new Plat("category-1", "Brik", "Description", 4.5,
                "/menus/plats/dish-1/image", true, 10, "gluten");
        plat.setId("dish-1");
        when(platRepository.findById("dish-1")).thenReturn(Optional.of(plat));
        when(platRepository.save(any(Plat.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Plat result = controller.updatePlat(
                "dish-1",
                new PlatRequest("Brik revisité", "Nouvelle description", 5.0,
                        null, true, 12, "gluten"));

        assertEquals("/menus/plats/dish-1/image", result.getImageUrl());
    }

    @Test
    void createsDishWithCategoriesWithoutMenuAssociation() {
        Menu menu = new Menu(1, "Menu du jour", null, StatutMenu.ACTIF);
        menu.setId("menu-1");
        Categorie categorie = new Categorie("Entrées", 0);
        categorie.setId("category-1");
        Categorie secondCategorie = new Categorie("Promotions", 1);
        secondCategorie.setId("category-2");
        when(menuRepository.findById("menu-1")).thenReturn(Optional.of(menu));
        when(categorieRepository.findById("category-1")).thenReturn(Optional.of(categorie));
        when(categorieRepository.findById("category-2")).thenReturn(Optional.of(secondCategorie));
        when(platRepository.save(any(Plat.class))).thenAnswer(invocation -> {
            Plat plat = invocation.getArgument(0);
            plat.setId("dish-1");
            return plat;
        });
        Plat created = controller.createPlat(
                "menu-1",
                new PlatRequest("Brik", "Description", 4.5, null, true, 10, "gluten",
                        List.of("category-1", "category-2")));

        assertEquals("dish-1", created.getId());
        assertNull(created.getImageUrl());
        assertEquals("menu-1", created.getMenuId());
        assertEquals(List.of("category-1", "category-2"), created.getCategorieIds());
        verify(platImageStorageService, org.mockito.Mockito.never()).replace(any(), any());
    }

    @Test
    void includesDishInEveryCategoryAssignedToTheDish() {
        Menu menu = new Menu(1, "Menu du jour", null, StatutMenu.ACTIF);
        menu.setId("menu-1");
        when(menuRepository.findById("menu-1")).thenReturn(Optional.of(menu));
        Categorie first = new Categorie("Entrées", 0);
        first.setId("category-1");
        Categorie second = new Categorie("Promotions", 1);
        second.setId("category-2");
        when(categorieRepository.findById("category-1")).thenReturn(Optional.of(first));
        when(categorieRepository.findById("category-2")).thenReturn(Optional.of(second));
        Plat dish = new Plat("menu-1", List.of("category-1", "category-2"),
                "Brik", null, 4.5, null, true, 10, "gluten");
        dish.setId("dish-1");
        when(platRepository.findByMenuId("menu-1")).thenReturn(List.of(dish));

        Map<String, Object> response = controller.getMenuComplet("menu-1");
        var completeMenu = (com.yallafood.menuservice.dto.MenuCompleteResponse) response.get("menu");

        assertEquals(2, completeMenu.categories().size());
        assertEquals("dish-1", completeMenu.categories().get(0).plats().get(0).getId());
        assertEquals("dish-1", completeMenu.categories().get(1).plats().get(0).getId());
    }

    @Test
    void deletingMenuPreservesItsStandaloneCategories() {
        Menu menu = new Menu(1, "Menu du jour", null, StatutMenu.BROUILLON);
        menu.setId("menu-1");
        Categorie categorie = new Categorie("menu-1", "Entrées", 0);
        categorie.setId("categorie-1");
        when(menuRepository.findById("menu-1")).thenReturn(Optional.of(menu));
        when(categorieRepository.findByMenuIdOrderByOrdreAsc("menu-1"))
                .thenReturn(List.of(categorie));

        controller.deleteMenu("menu-1");

        assertNull(categorie.getMenuId());
        verify(categorieRepository).save(categorie);
        verify(categorieRepository, org.mockito.Mockito.never()).delete(categorie);
        verify(platImageStorageService).deleteMenu("menu-1");
        verify(menuRepository).delete(menu);
    }
}
