package com.yallafood.menuservice.controller;

import com.yallafood.menuservice.client.RestaurantClient;
import com.yallafood.menuservice.dto.CategorieCompleteResponse;
import com.yallafood.menuservice.dto.CategorieRequest;
import com.yallafood.menuservice.dto.MenuCatalogResponse;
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
import com.yallafood.menuservice.service.PlatImageStorageService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Comparator;

@RestController
@RequestMapping("/menus")
public class MenuController {

    private final MenuRepository menuRepository;
    private final CategorieRepository categorieRepository;
    private final PlatRepository platRepository;
    private final RestaurantClient restaurantClient;
    private final MenuEventPublisher eventPublisher;
    private final PlatImageStorageService platImageStorageService;

    @Value("${server.port:8085}")
    private String port = "8085";

    public MenuController(
            MenuRepository menuRepository,
            CategorieRepository categorieRepository,
            PlatRepository platRepository,
            RestaurantClient restaurantClient,
            MenuEventPublisher eventPublisher,
            PlatImageStorageService platImageStorageService) {
        this.menuRepository = menuRepository;
        this.categorieRepository = categorieRepository;
        this.platRepository = platRepository;
        this.restaurantClient = restaurantClient;
        this.eventPublisher = eventPublisher;
        this.platImageStorageService = platImageStorageService;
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
        menus = menus.stream()
                .sorted(Comparator.comparingInt(Menu::getOrdre)
                        .thenComparing(Menu::getNom, String.CASE_INSENSITIVE_ORDER))
                .toList();
        return Map.of("instance_port", port, "menus", menus);
    }

    @GetMapping("/admin")
    public MenuCatalogResponse getAdminMenuCatalog(
            @RequestParam(required = false) Integer restaurantId,
            @RequestParam(required = false) String statut,
            @RequestParam(required = false) String search) {
        StatutMenu menuStatus = null;
        if (statut != null && !statut.isBlank()) {
            try {
                menuStatus = StatutMenu.valueOf(statut.trim().toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException exception) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Statut de menu invalide.", exception);
            }
        }
        return new MenuCatalogResponse(
                port, menuRepository.findCatalog(restaurantId, menuStatus, search));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Menu createMenu(@Valid @RequestBody MenuRequest request) {
        restaurantClient.findById(request.restaurantId());
        Menu menu = new Menu(request.restaurantId(), request.nom(), request.description(), request.statut());
        menu.setOrdre(request.ordre() == null ? 0 : request.ordre());
        return menuRepository.save(menu);
    }

    @GetMapping("/{id}/complet")
    public Map<String, Object> getMenuComplet(@PathVariable String id) {
        Menu menu = findMenu(id);
        List<CategorieCompleteResponse> categories = categoriesForMenu(menu)
                .stream()
                .map(categorie -> new CategorieCompleteResponse(
                        categorie, platsForMenuCategory(menu, categorie)))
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
                        menu.getImageUrl(),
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
        if (request.ordre() != null) {
            menu.setOrdre(request.ordre());
        }
        return menuRepository.save(menu);
    }

    @PostMapping(value = "/{menuId}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Menu uploadMenuImage(
            @PathVariable String menuId, @RequestPart("image") MultipartFile image) {
        Menu menu = findMenu(menuId);
        platImageStorageService.replaceMenu(menuId, image);
        menu.setImageUrl("/menus/" + menuId + "/image");
        return menuRepository.save(menu);
    }

    @GetMapping("/{menuId}/image")
    public ResponseEntity<Resource> getMenuImage(@PathVariable String menuId) {
        findMenu(menuId);
        PlatImageStorageService.StoredImage storedImage = platImageStorageService.findMenuImage(menuId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(storedImage.contentType()))
                .cacheControl(CacheControl.noCache())
                .header("X-Content-Type-Options", "nosniff")
                .body(storedImage.resource());
    }

    @DeleteMapping("/{menuId}/image")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMenuImage(@PathVariable String menuId) {
        Menu menu = findMenu(menuId);
        platImageStorageService.deleteMenu(menuId);
        menu.setImageUrl(null);
        menuRepository.save(menu);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMenu(@PathVariable String id) {
        Menu menu = findMenu(id);
        Map<String, Plat> menuPlats = new LinkedHashMap<>();
        platRepository.findByMenuId(id).forEach(plat -> menuPlats.put(plat.getId(), plat));
        List<Categorie> legacyCategories = categorieRepository.findByMenuIdOrderByOrdreAsc(id);
        legacyCategories.forEach(categorie -> platRepository.findByCategorieId(categorie.getId())
                .forEach(plat -> menuPlats.put(plat.getId(), plat)));
        menuPlats.values().forEach(plat -> {
            platImageStorageService.delete(plat.getId());
            platRepository.delete(plat);
        });
        platImageStorageService.deleteMenu(id);
        legacyCategories.forEach(categorie -> {
            categorie.setMenuId(null);
            categorieRepository.save(categorie);
        });
        menuRepository.delete(menu);
    }

    @GetMapping("/categories")
    public List<Categorie> getCategories() {
        return categorieRepository.findAllByOrderByOrdreAsc();
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public Categorie createCategorie(@Valid @RequestBody CategorieRequest request) {
        return categorieRepository.save(new Categorie(request.nom(), request.ordre()));
    }

    @GetMapping("/{menuId}/categories")
    public List<Categorie> getCategories(@PathVariable String menuId) {
        return categoriesForMenu(findMenu(menuId));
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
        if (categorie.getMenuId() != null
                || !platRepository.findByCategorieIdsContaining(categorieId).isEmpty()
                || !platRepository.findByCategorieId(categorieId).isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Retirez d'abord cette catégorie des plats.");
        }
        categorieRepository.delete(categorie);
    }

    @PostMapping("/{menuId}/plats")
    @ResponseStatus(HttpStatus.CREATED)
    public Plat createPlat(@PathVariable String menuId, @Valid @RequestBody PlatRequest request) {
        findMenu(menuId);
        List<String> categorieIds = validateDishCategories(request.categorieIds());
        Plat plat = new Plat(
                menuId,
                categorieIds,
                request.nom(),
                request.description(),
                request.prix(),
                request.imageUrl(),
                request.disponible(),
                request.tempsPreparation(),
                request.allergenes());
        plat.setOrdre(request.ordre() == null ? 0 : request.ordre());
        return platRepository.save(plat);
    }

    @GetMapping("/plats/{platId}/image")
    public ResponseEntity<Resource> getPlatImage(@PathVariable String platId) {
        PlatImageStorageService.StoredImage storedImage = platImageStorageService.findImage(platId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(storedImage.contentType()))
                .cacheControl(CacheControl.noCache())
                .header("X-Content-Type-Options", "nosniff")
                .body(storedImage.resource());
    }

    @DeleteMapping("/plats/{platId}/image")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePlatImage(@PathVariable String platId) {
        Plat plat = findPlat(platId);
        platImageStorageService.delete(platId);
        plat.setImageUrl(null);
        platRepository.save(plat);
    }

    @PostMapping(value = "/plats/{platId}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Plat uploadPlatImage(
            @PathVariable String platId, @RequestPart("image") MultipartFile image) {
        Plat plat = findPlat(platId);
        platImageStorageService.replace(platId, image);
        plat.setImageUrl("/menus/plats/" + platId + "/image");
        return platRepository.save(plat);
    }

    @GetMapping("/categories/{categorieId}/plats")
    public List<Plat> getPlats(@PathVariable String categorieId) {
        findCategorie(categorieId);
        Map<String, Plat> plats = new LinkedHashMap<>();
        platRepository.findByCategorieIdsContaining(categorieId)
                .forEach(plat -> plats.put(plat.getId(), plat));
        platRepository.findByCategorieId(categorieId).forEach(plat -> plats.put(plat.getId(), plat));
        return List.copyOf(plats.values());
    }

    @GetMapping("/plats/{platId}")
    public Plat getPlat(@PathVariable String platId) {
        return findPlat(platId);
    }

    @PutMapping("/plats/{platId}")
    public Plat updatePlat(@PathVariable String platId, @Valid @RequestBody PlatRequest request) {
        Plat plat = findPlat(platId);
        updatePlat(plat, request, request.categorieIds());
        return platRepository.save(plat);
    }

    @PutMapping("/{menuId}/plats/{platId}")
    public Plat updatePlatForMenu(
            @PathVariable String menuId,
            @PathVariable String platId,
            @Valid @RequestBody PlatRequest request) {
        Menu menu = findMenu(menuId);
        Plat plat = findPlat(platId);
        if (!Objects.equals(plat.getMenuId(), menuId)
                && !belongsToLegacyMenu(plat, menuId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Plat introuvable dans ce menu : " + platId);
        }
        List<String> categorieIds = request.categorieIds() == null
                ? plat.getCategorieIds() : request.categorieIds();
        plat.setMenuId(menu.getId());
        plat.setCategorieId(null);
        updatePlat(plat, request, categorieIds);
        return platRepository.save(plat);
    }

    private void updatePlat(Plat plat, PlatRequest request, List<String> categorieIds) {
        updatePlatFields(
                plat,
                request.nom(),
                request.description(),
                request.prix(),
                request.disponible(),
                request.tempsPreparation(),
                request.allergenes());
        if (categorieIds != null) {
            plat.setCategorieIds(validateDishCategories(categorieIds));
        }
        if (request.imageUrl() != null) {
            plat.setImageUrl(request.imageUrl());
        }
        if (request.ordre() != null) {
            plat.setOrdre(request.ordre());
        }
    }

    @DeleteMapping("/plats/{platId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePlat(@PathVariable String platId) {
        Plat plat = findPlat(platId);
        platImageStorageService.delete(platId);
        platRepository.delete(plat);
    }

    private List<Categorie> categoriesForMenu(Menu menu) {
        Map<String, Categorie> categories = new LinkedHashMap<>();
        platRepository.findByMenuId(menu.getId()).stream()
                .flatMap(plat -> plat.getCategorieIds().stream())
                .distinct()
                .forEach(id -> {
                    Categorie categorie = findCategorie(id);
                    categories.put(id, categorie);
                });
        categorieRepository.findByMenuIdOrderByOrdreAsc(menu.getId())
                .forEach(categorie -> categories.putIfAbsent(categorie.getId(), categorie));
        return categories.values().stream()
                .sorted(java.util.Comparator.comparingInt(Categorie::getOrdre)
                        .thenComparing(Categorie::getNom, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private List<Plat> platsForMenuCategory(Menu menu, Categorie categorie) {
        Map<String, Plat> plats = new LinkedHashMap<>();
        platRepository.findByMenuId(menu.getId()).stream()
                .filter(plat -> plat.getCategorieIds().contains(categorie.getId()))
                .forEach(plat -> plats.put(plat.getId(), plat));
        if (Objects.equals(categorie.getMenuId(), menu.getId())) {
            platRepository.findByCategorieId(categorie.getId())
                    .forEach(plat -> plats.putIfAbsent(plat.getId(), plat));
        }
        return plats.values().stream()
                .sorted(Comparator.comparingInt(Plat::getOrdre)
                        .thenComparing(Plat::getNom, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private List<String> validateCategoryIds(List<String> categorieIds) {
        if (categorieIds == null || categorieIds.isEmpty()) {
            return List.of();
        }
        return categorieIds.stream().filter(Objects::nonNull).distinct().peek(this::findCategorie).toList();
    }

    private List<String> validateDishCategories(List<String> categorieIds) {
        List<String> validatedIds = validateCategoryIds(categorieIds);
        if (validatedIds.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Associez le plat à au moins une catégorie.");
        }
        return validatedIds;
    }

    private boolean belongsToLegacyMenu(Plat plat, String menuId) {
        if (plat.getCategorieId() == null) {
            return false;
        }
        Categorie legacyCategory = categorieRepository.findById(plat.getCategorieId()).orElse(null);
        return legacyCategory != null && Objects.equals(legacyCategory.getMenuId(), menuId);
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

    private static void updatePlatFields(
            Plat plat,
            String nom,
            String description,
            double prix,
            Boolean disponible,
            int tempsPreparation,
            String allergenes) {
        plat.setNom(nom);
        plat.setDescription(description);
        plat.setPrix(prix);
        plat.setDisponible(disponible == null || disponible);
        plat.setTempsPreparation(tempsPreparation);
        plat.setAllergenes(allergenes);
    }
}
