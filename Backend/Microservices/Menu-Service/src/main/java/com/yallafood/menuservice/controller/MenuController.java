package com.yallafood.menuservice.controller;

import com.yallafood.menuservice.client.RestaurantClient;
import com.yallafood.menuservice.dto.CategorieCompleteResponse;
import com.yallafood.menuservice.dto.CategorieRequest;
import com.yallafood.menuservice.dto.MenuCompleteResponse;
import com.yallafood.menuservice.dto.MenuRequest;
import com.yallafood.menuservice.dto.MenuResponse;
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
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/menus")
public class MenuController {

    private final MenuRepository menuRepository;
    private final CategorieRepository categorieRepository;
    private final PlatRepository platRepository;
    private final RestaurantClient restaurantClient;
    private final MenuEventPublisher eventPublisher;

    @Value("${server.port:8085}")
    private String port = "8085";

    public MenuController(
            MenuRepository menuRepository,
            CategorieRepository categorieRepository,
            PlatRepository platRepository,
            RestaurantClient restaurantClient,
            MenuEventPublisher eventPublisher) {
        this.menuRepository = menuRepository;
        this.categorieRepository = categorieRepository;
        this.platRepository = platRepository;
        this.restaurantClient = restaurantClient;
        this.eventPublisher = eventPublisher;
    }

    @GetMapping("/test")
    public String tester() {
        return "Menu-Service fonctionne correctement sur le port : " + port;
    }

    @GetMapping("/status")
    public Map<String, String> status() {
        Map<String, String> info = new HashMap<>();
        info.put("service", "MENU-SERVICE");
        info.put("port", port);
        info.put("status", "UP");
        return info;
    }

    @GetMapping
    public Map<String, Object> getAllMenus(@RequestParam(required = false) Integer restaurantId) {
        List<Menu> menus = restaurantId == null
                ? menuRepository.findAll()
                : menuRepository.findByRestaurantId(restaurantId);
        return Map.of("instance_port", port, "menus", menus);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Menu createMenu(@Valid @RequestBody MenuRequest request) {
        restaurantClient.findById(request.restaurantId());
        Menu menu = new Menu(request.restaurantId(), request.nom(), request.description(), request.statut());
        return menuRepository.save(menu);
    }

    @GetMapping("/{id}/complet")
    public Map<String, Object> getMenuComplet(@PathVariable String id) {
        Menu menu = findMenu(id);
        List<CategorieCompleteResponse> categories = categorieRepository
                .findByMenuIdOrderByOrdreAsc(id)
                .stream()
                .map(categorie -> new CategorieCompleteResponse(
                        categorie, platRepository.findByCategorieId(categorie.getId())))
                .toList();
        return Map.of("instance_port", port, "menu", new MenuCompleteResponse(menu, categories));
    }

    @GetMapping("/{id}")
    public Map<String, Object> getMenuById(@PathVariable String id) {
        Menu menu = findMenu(id);
        RestaurantResponse restaurant = restaurantClient.findById(menu.getRestaurantId());
        eventPublisher.publishViewed(menu.getId());
        return Map.of(
                "instance_port", port,
                "menu", new MenuResponse(
                        menu.getId(),
                        menu.getRestaurantId(),
                        menu.getNom(),
                        menu.getDescription(),
                        menu.getStatut(),
                        menu.getDateCreation(),
                        restaurant));
    }

    @PutMapping("/{id}")
    public Menu updateMenu(@PathVariable String id, @Valid @RequestBody MenuRequest request) {
        Menu menu = findMenu(id);
        restaurantClient.findById(request.restaurantId());
        menu.setRestaurantId(request.restaurantId());
        menu.setNom(request.nom());
        menu.setDescription(request.description());
        menu.setStatut(request.statut() == null ? StatutMenu.BROUILLON : request.statut());
        return menuRepository.save(menu);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMenu(@PathVariable String id) {
        Menu menu = findMenu(id);
        List<Categorie> categories = categorieRepository.findByMenuIdOrderByOrdreAsc(id);
        categories.forEach(categorie -> platRepository.deleteByCategorieId(categorie.getId()));
        categorieRepository.deleteByMenuId(id);
        menuRepository.delete(menu);
    }

    @PostMapping("/{menuId}/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public Categorie createCategorie(
            @PathVariable String menuId, @Valid @RequestBody CategorieRequest request) {
        findMenu(menuId);
        return categorieRepository.save(new Categorie(menuId, request.nom(), request.ordre()));
    }

    @GetMapping("/{menuId}/categories")
    public List<Categorie> getCategories(@PathVariable String menuId) {
        findMenu(menuId);
        return categorieRepository.findByMenuIdOrderByOrdreAsc(menuId);
    }

    @GetMapping("/categories/{categorieId}")
    public Categorie getCategorie(@PathVariable String categorieId) {
        return findCategorie(categorieId);
    }

    @PutMapping("/categories/{categorieId}")
    public Categorie updateCategorie(
            @PathVariable String categorieId, @Valid @RequestBody CategorieRequest request) {
        Categorie categorie = findCategorie(categorieId);
        categorie.setNom(request.nom());
        categorie.setOrdre(request.ordre());
        return categorieRepository.save(categorie);
    }

    @DeleteMapping("/categories/{categorieId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategorie(@PathVariable String categorieId) {
        Categorie categorie = findCategorie(categorieId);
        platRepository.deleteByCategorieId(categorieId);
        categorieRepository.delete(categorie);
    }

    @PostMapping("/categories/{categorieId}/plats")
    @ResponseStatus(HttpStatus.CREATED)
    public Plat createPlat(@PathVariable String categorieId, @Valid @RequestBody PlatRequest request) {
        findCategorie(categorieId);
        return platRepository.save(new Plat(
                categorieId,
                request.nom(),
                request.description(),
                request.prix(),
                request.imageUrl(),
                request.disponible(),
                request.tempsPreparation(),
                request.allergenes()));
    }

    @GetMapping("/categories/{categorieId}/plats")
    public List<Plat> getPlats(@PathVariable String categorieId) {
        findCategorie(categorieId);
        return platRepository.findByCategorieId(categorieId);
    }

    @GetMapping("/plats/{platId}")
    public Plat getPlat(@PathVariable String platId) {
        return findPlat(platId);
    }

    @PutMapping("/plats/{platId}")
    public Plat updatePlat(@PathVariable String platId, @Valid @RequestBody PlatRequest request) {
        Plat plat = findPlat(platId);
        plat.setNom(request.nom());
        plat.setDescription(request.description());
        plat.setPrix(request.prix());
        plat.setImageUrl(request.imageUrl());
        plat.setDisponible(request.disponible() == null || request.disponible());
        plat.setTempsPreparation(request.tempsPreparation());
        plat.setAllergenes(request.allergenes());
        return platRepository.save(plat);
    }

    @DeleteMapping("/plats/{platId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePlat(@PathVariable String platId) {
        platRepository.delete(findPlat(platId));
    }

    private Menu findMenu(String id) {
        return menuRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Menu introuvable : " + id));
    }

    private Categorie findCategorie(String id) {
        return categorieRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Catégorie introuvable : " + id));
    }

    private Plat findPlat(String id) {
        return platRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Plat introuvable : " + id));
    }
}
