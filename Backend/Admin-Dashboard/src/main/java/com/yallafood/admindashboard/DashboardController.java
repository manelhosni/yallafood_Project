package com.yallafood.admindashboard;

import com.yallafood.admindashboard.dto.RestaurantForm;
import com.yallafood.admindashboard.dto.RestaurateurForm;
import com.yallafood.admindashboard.service.MenuAdminService;
import com.yallafood.admindashboard.service.RestaurantAdminService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;

@Controller
public class DashboardController {

    private final RestaurantAdminService restaurantService;
    private final MenuAdminService menuService;

    public DashboardController(RestaurantAdminService restaurantService, MenuAdminService menuService) {
        this.restaurantService = restaurantService;
        this.menuService = menuService;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        populateRestaurants(model);
        model.addAttribute("restaurantForm", new RestaurantForm());
        model.addAttribute("restaurantFormAction", "/restaurants");
        model.addAttribute("restaurateurForm", new RestaurateurForm());
        return "dashboard";
    }

    @GetMapping("/menus")
    public String menus(Model model) {
        populateRestaurants(model);
        populateMenus(model);
        model.addAttribute("menuPage", true);
        return "menus";
    }

    @GetMapping("/restaurants")
    public String restaurants() {
        return "redirect:/#restaurants";
    }

    @PostMapping("/menus/create")
    public String createMenu(
            @org.springframework.web.bind.annotation.RequestParam Integer restaurantId,
            @org.springframework.web.bind.annotation.RequestParam String nom,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String description,
            @org.springframework.web.bind.annotation.RequestParam String statut,
            @org.springframework.web.bind.annotation.RequestParam(required = false) List<String> categorieIds,
            RedirectAttributes redirectAttributes) {
        return performMenuAction(
                () -> menuService.createMenu(restaurantId, nom, description, statut, categorieIds),
                "Menu créé avec succès.",
                redirectAttributes);
    }

    @PostMapping("/menus/{id}/update")
    public String updateMenu(
            @PathVariable String id,
            @org.springframework.web.bind.annotation.RequestParam Integer restaurantId,
            @org.springframework.web.bind.annotation.RequestParam String nom,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String description,
            @org.springframework.web.bind.annotation.RequestParam String statut,
            @org.springframework.web.bind.annotation.RequestParam(required = false) List<String> categorieIds,
            RedirectAttributes redirectAttributes) {
        return performMenuAction(
                () -> menuService.updateMenu(id, restaurantId, nom, description, statut, categorieIds),
                "Menu modifié avec succès.",
                redirectAttributes);
    }

    @PostMapping("/menus/{id}/delete")
    public String deleteMenu(@PathVariable String id, RedirectAttributes redirectAttributes) {
        return performMenuAction(
                () -> menuService.deleteMenu(id), "Menu et contenu supprimés.", redirectAttributes);
    }

    @PostMapping("/categories")
    public String createCategorie(
            @org.springframework.web.bind.annotation.RequestParam String nom,
            @org.springframework.web.bind.annotation.RequestParam int ordre,
            RedirectAttributes redirectAttributes) {
        return performMenuAction(
                () -> menuService.createCategorie(nom, ordre),
                "Catégorie créée avec succès.",
                redirectAttributes);
    }

    @PostMapping("/categories/{id}/update")
    public String updateCategorie(
            @PathVariable String id,
            @org.springframework.web.bind.annotation.RequestParam String nom,
            @org.springframework.web.bind.annotation.RequestParam int ordre,
            RedirectAttributes redirectAttributes) {
        return performMenuAction(
                () -> menuService.updateCategorie(id, nom, ordre),
                "Catégorie modifiée avec succès.",
                redirectAttributes);
    }

    @PostMapping("/categories/{id}/delete")
    public String deleteCategorie(@PathVariable String id, RedirectAttributes redirectAttributes) {
        return performMenuAction(
                () -> menuService.deleteCategorie(id),
                "Cat?gorie supprim?e.",
                redirectAttributes);
    }

    @PostMapping("/menus/{menuId}/plats")
    public String createPlat(
            @PathVariable String menuId,
            @org.springframework.web.bind.annotation.RequestParam List<String> categorieIds,
            @org.springframework.web.bind.annotation.RequestParam String nom,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String description,
            @org.springframework.web.bind.annotation.RequestParam double prix,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "false") boolean disponible,
            @org.springframework.web.bind.annotation.RequestParam int tempsPreparation,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String allergenes,
            RedirectAttributes redirectAttributes) {
        return performMenuAction(
                () -> menuService.createPlat(
                        menuId, categorieIds, nom, description, prix, disponible, tempsPreparation, allergenes),
                "Plat créé avec succès.",
                redirectAttributes);
    }

    @PostMapping("/menus/{menuId}/plats/{id}/update")
    public String updatePlat(
            @PathVariable String menuId,
            @PathVariable String id,
            @org.springframework.web.bind.annotation.RequestParam List<String> categorieIds,
            @org.springframework.web.bind.annotation.RequestParam String nom,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String description,
            @org.springframework.web.bind.annotation.RequestParam double prix,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "false") boolean disponible,
            @org.springframework.web.bind.annotation.RequestParam int tempsPreparation,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String allergenes,
            RedirectAttributes redirectAttributes) {
        return performMenuAction(
                () -> menuService.updatePlat(
                        menuId, id, categorieIds, nom, description, prix, disponible, tempsPreparation, allergenes),
                "Plat modifié avec succès.",
                redirectAttributes);
    }

    @GetMapping("/plats/{id}/image")
    public ResponseEntity<byte[]> getPlatImage(@PathVariable String id) {
        ResponseEntity<byte[]> image = menuService.getPlatImage(id);
        HttpHeaders headers = new HttpHeaders();
        if (image.getHeaders().getContentType() != null) {
            headers.setContentType(image.getHeaders().getContentType());
        }
        headers.set("X-Content-Type-Options", "nosniff");
        headers.setCacheControl("no-cache");
        return ResponseEntity.status(image.getStatusCode()).headers(headers).body(image.getBody());
    }

    @PostMapping("/plats/{id}/delete")
    public String deletePlat(@PathVariable String id, RedirectAttributes redirectAttributes) {
        return performMenuAction(
                () -> menuService.deletePlat(id), "Plat supprimé avec succès.", redirectAttributes);
    }

    @PostMapping("/restaurateurs")
    public String createRestaurateur(
            @Valid @ModelAttribute("restaurateurForm") RestaurateurForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            populateRestaurants(model);
            populateMenus(model);
            model.addAttribute("restaurantForm", new RestaurantForm());
            model.addAttribute("restaurantFormAction", "/restaurants");
            return "dashboard";
        }

        try {
            restaurantService.createRestaurateur(form);
            redirectAttributes.addFlashAttribute(
                    "restaurateurSuccessMessage", "Restaurateur ajouté avec succès.");
            return "redirect:/#restaurateurs";
        } catch (RestClientResponseException exception) {
            populateRestaurants(model);
            populateMenus(model);
            model.addAttribute("restaurantForm", new RestaurantForm());
            model.addAttribute("restaurantFormAction", "/restaurants");
            model.addAttribute("restaurateurError", restaurateurErrorMessage(exception));
            return "dashboard";
        } catch (ResourceAccessException exception) {
            populateRestaurants(model);
            populateMenus(model);
            model.addAttribute("restaurantForm", new RestaurantForm());
            model.addAttribute("restaurantFormAction", "/restaurants");
            model.addAttribute("restaurateurError", gatewayUnavailableMessage());
            return "dashboard";
        }
    }

    @PostMapping("/restaurants")
    public String createRestaurant(
            @Valid @ModelAttribute("restaurantForm") RestaurantForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            populateRestaurants(model);
            populateMenus(model);
            model.addAttribute("restaurantFormAction", "/restaurants");
            model.addAttribute("restaurateurForm", new RestaurateurForm());
            return "dashboard";
        }

        try {
            restaurantService.create(form);
            redirectAttributes.addFlashAttribute("successMessage", "Restaurant ajouté avec succès.");
            return "redirect:/#restaurants";
        } catch (RestClientResponseException exception) {
            populateRestaurants(model);
            populateMenus(model);
            model.addAttribute("restaurantError", remoteErrorMessage(exception));
            model.addAttribute("restaurateurForm", new RestaurateurForm());
            return "dashboard";
        } catch (ResourceAccessException exception) {
            populateRestaurants(model);
            populateMenus(model);
            model.addAttribute("restaurantError", gatewayUnavailableMessage());
            model.addAttribute("restaurateurForm", new RestaurateurForm());
            return "dashboard";
        }
    }

    @GetMapping("/restaurants/{id}/edit")
    public String editRestaurant(@PathVariable Integer id, Model model, RedirectAttributes redirectAttributes) {
        try {
            populateRestaurants(model);
            populateMenus(model);
            model.addAttribute("restaurantForm", RestaurantForm.from(restaurantService.getRestaurant(id)));
            model.addAttribute("restaurateurForm", new RestaurateurForm());
            model.addAttribute("editingRestaurantId", id);
            model.addAttribute("restaurantFormAction", "/restaurants/" + id);
            return "dashboard";
        } catch (RestClientResponseException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", remoteErrorMessage(exception));
            return "redirect:/#restaurants";
        } catch (ResourceAccessException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", gatewayUnavailableMessage());
            return "redirect:/#restaurants";
        }
    }

    @PostMapping("/restaurants/{id}")
    public String updateRestaurant(
            @PathVariable Integer id,
            @Valid @ModelAttribute("restaurantForm") RestaurantForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            try {
                populateRestaurants(model);
                populateMenus(model);
                model.addAttribute("editingRestaurantId", id);
                model.addAttribute("restaurantFormAction", "/restaurants/" + id);
                model.addAttribute("restaurateurForm", new RestaurateurForm());
                return "dashboard";
            } catch (ResourceAccessException exception) {
                redirectAttributes.addFlashAttribute("errorMessage", gatewayUnavailableMessage());
                return "redirect:/#restaurants";
            }
        }

        try {
            restaurantService.update(id, form);
            redirectAttributes.addFlashAttribute("successMessage", "Restaurant modifié avec succès.");
            return "redirect:/#restaurants";
        } catch (RestClientResponseException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", remoteErrorMessage(exception));
            return "redirect:/#restaurants";
        } catch (ResourceAccessException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", gatewayUnavailableMessage());
            return "redirect:/#restaurants";
        }
    }

    @PostMapping("/restaurants/{id}/delete")
    public String deleteRestaurant(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
        try {
            restaurantService.delete(id);
            redirectAttributes.addFlashAttribute("successMessage", "Restaurant supprimé avec succès.");
        } catch (RestClientResponseException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", remoteErrorMessage(exception));
        } catch (ResourceAccessException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", gatewayUnavailableMessage());
        }
        return "redirect:/#restaurants";
    }

    private void populateRestaurants(Model model) {
        try {
            model.addAttribute("restaurants", restaurantService.getRestaurants());
            model.addAttribute("restaurateurs", restaurantService.getRestaurateurs());
        } catch (ResourceAccessException exception) {
            model.addAttribute("restaurants", List.of());
            model.addAttribute("restaurateurs", List.of());
            model.addAttribute("restaurantLoadError", gatewayUnavailableMessage());
        } catch (RestClientResponseException exception) {
            model.addAttribute("restaurants", List.of());
            model.addAttribute("restaurateurs", List.of());
            model.addAttribute("restaurantLoadError", remoteErrorMessage(exception));
        }
    }

    private void populateMenus(Model model) {
        try {
            model.addAttribute("menuViews", menuService.getMenus());
            model.addAttribute("categories", menuService.getCategories());
        } catch (ResourceAccessException exception) {
            model.addAttribute("menuViews", List.of());
            model.addAttribute("categories", List.of());
            model.addAttribute("menuLoadError", "Impossible de joindre l'API Gateway ou le Menu-Service.");
        } catch (RestClientResponseException exception) {
            model.addAttribute("menuViews", List.of());
            model.addAttribute("categories", List.of());
            model.addAttribute("menuLoadError", "Le Menu-Service a refusé la lecture des menus (HTTP "
                    + exception.getStatusCode().value() + "). Vérifiez ses rôles et sa disponibilité.");
        }
    }

    private String performMenuAction(
            Runnable action, String successMessage, RedirectAttributes redirectAttributes) {
        try {
            action.run();
            redirectAttributes.addFlashAttribute("menuSuccessMessage", successMessage);
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode() == HttpStatus.CONFLICT) {
                redirectAttributes.addFlashAttribute(
                        "menuError",
                        "Cette catégorie est utilisée. Retirez d'abord les plats de cette association avant de dissocier ou supprimer la catégorie.");
                return "redirect:/menus";
            }
            String message = exception.getStatusCode() == HttpStatus.NOT_FOUND
                    ? "La ressource demandée n'existe plus."
                    : "Le Menu-Service a refusé l'opération (HTTP " + exception.getStatusCode().value()
                            + "). Vérifiez les champs et les autorisations.";
            redirectAttributes.addFlashAttribute("menuError", message);
        } catch (ResourceAccessException exception) {
            redirectAttributes.addFlashAttribute(
                    "menuError", "Impossible de joindre l'API Gateway ou le Menu-Service.");
        }
        return "redirect:/menus";
    }

    private static String gatewayUnavailableMessage() {
        return "Impossible de joindre l'API Gateway. Vérifiez qu'elle est démarrée sur le port configuré.";
    }

    private static String remoteErrorMessage(RestClientResponseException exception) {
        if (exception.getStatusCode() == HttpStatus.CONFLICT) {
            return "La suppression est impossible car ce restaurant est encore utilisé, ou les données entrent en conflit.";
        }
        if (exception.getStatusCode() == HttpStatus.NOT_FOUND) {
            return "Le restaurant demandé n'existe plus.";
        }
        if (exception.getStatusCode().is4xxClientError()) {
            return "Les données du restaurant sont invalides. Vérifiez les champs et le restaurateur sélectionné.";
        }
        return "Le service Restaurant a rencontré une erreur. Réessayez plus tard.";
    }

    private static String restaurateurErrorMessage(RestClientResponseException exception) {
        if (exception.getStatusCode() == HttpStatus.CONFLICT) {
            return "Cette adresse e-mail est déjà utilisée par un autre restaurateur.";
        }
        if (exception.getStatusCode().is4xxClientError()) {
            return "Les informations du restaurateur sont invalides. Vérifiez le nom, le prénom et l'adresse e-mail.";
        }
        return "Le service Restaurant a rencontré une erreur. Réessayez plus tard.";
    }
}
