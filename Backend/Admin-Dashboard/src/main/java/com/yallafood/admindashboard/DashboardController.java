package com.yallafood.admindashboard;

import com.yallafood.admindashboard.dto.RestaurantForm;
import com.yallafood.admindashboard.dto.RestaurantSummary;
import com.yallafood.admindashboard.dto.RestaurateurForm;
import com.yallafood.admindashboard.dto.CategorieAdminDto;
import com.yallafood.admindashboard.dto.CommandeAdminDto;
import com.yallafood.admindashboard.dto.CommandeAdminForm;
import com.yallafood.admindashboard.dto.CommandeLigneForm;
import com.yallafood.admindashboard.dto.CommandePlatOptionAdminDto;
import com.yallafood.admindashboard.dto.CommandeRequestAdminDto;
import com.yallafood.admindashboard.dto.LigneCommandeRequestAdminDto;
import com.yallafood.admindashboard.dto.NotificationAdminDto;
import com.yallafood.admindashboard.dto.NotificationAdminForm;
import com.yallafood.admindashboard.dto.NotificationRequestAdminDto;
import com.yallafood.admindashboard.dto.TrackedCommandeAdminDto;
import com.yallafood.admindashboard.dto.PlatAdminDto;
import com.yallafood.admindashboard.dto.MenuAdminDto;
import com.yallafood.admindashboard.service.CommandeAdminService;
import com.yallafood.admindashboard.service.MenuAdminService;
import com.yallafood.admindashboard.service.NotificationAdminService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;

import java.util.Comparator;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.math.BigDecimal;

@Controller
public class DashboardController {

    private final RestaurantAdminService restaurantService;
    private final MenuAdminService menuService;
    private final CommandeAdminService commandeService;
    private final NotificationAdminService notificationService;

    public DashboardController(
            RestaurantAdminService restaurantService,
            MenuAdminService menuService,
            CommandeAdminService commandeService,
            NotificationAdminService notificationService) {
        this.restaurantService = restaurantService;
        this.menuService = menuService;
        this.commandeService = commandeService;
        this.notificationService = notificationService;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        populateRestaurants(model);
        model.addAttribute("activePage", "dashboard");
        model.addAttribute("restaurantForm", new RestaurantForm());
        model.addAttribute("restaurantFormAction", "/restaurants");
        model.addAttribute("restaurateurForm", new RestaurateurForm());
        return "dashboard";
    }

    @GetMapping("/commandes")
    public String commandes(
            @RequestParam(required = false) Long editId,
            @RequestParam(defaultValue = "false") boolean nouveau,
            Model model) {
        model.addAttribute("activePage", "commandes");
        List<CommandeAdminDto> orders = populateOrders(model);
        populateCommandeFormOptions(model);
        if (editId != null) {
            CommandeAdminDto order = orders.stream()
                    .filter(candidate -> candidate.id().equals(editId))
                    .findFirst()
                    .orElse(null);
            if (order == null) {
                model.addAttribute("commandeErrorMessage", "La commande demandée n'existe plus.");
            } else if (!"EN_ATTENTE".equals(order.statut())) {
                model.addAttribute("commandeErrorMessage",
                        "Seule une commande en attente peut être modifiée.");
            } else {
                model.addAttribute("editingOrder", order);
                model.addAttribute("commandeForm", CommandeAdminForm.from(order));
                model.addAttribute("commandeFormAction", "/commandes/" + order.id() + "/modifier");
                model.addAttribute("commandeFormIsEdit", true);
                model.addAttribute("showOrderForm", true);
            }
        } else if (nouveau) {
            model.addAttribute("commandeForm", new CommandeAdminForm());
            model.addAttribute("commandeFormAction", "/commandes");
            model.addAttribute("commandeFormIsEdit", false);
            model.addAttribute("showOrderForm", true);
        }
        return "commandes";
    }

    @PostMapping("/commandes")
    public String createCommande(
            @Valid @ModelAttribute("commandeForm") CommandeAdminForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("activePage", "commandes");
            model.addAttribute("commandeErrorMessage", validationMessage(bindingResult));
            populateOrders(model);
            populateCommandeFormOptions(model);
            model.addAttribute("commandeFormAction", "/commandes");
            model.addAttribute("commandeFormIsEdit", false);
            model.addAttribute("showOrderForm", true);
            return "commandes";
        }
        try {
            commandeService.create(toCommandeRequest(form));
            redirectAttributes.addFlashAttribute(
                    "commandeSuccessMessage", "La commande a été créée avec succès.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("commandeErrorMessage", exception.getMessage());
        } catch (RestClientResponseException exception) {
            redirectAttributes.addFlashAttribute("commandeErrorMessage", remoteOrderErrorMessage(exception));
        } catch (ResourceAccessException exception) {
            redirectAttributes.addFlashAttribute("commandeErrorMessage", commandeUnavailableMessage());
        } catch (IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("commandeErrorMessage", exception.getMessage());
        }
        return "redirect:/commandes";
    }

    @PostMapping("/commandes/{id}/modifier")
    public String updateCommande(
            @PathVariable Long id,
            @Valid @ModelAttribute("commandeForm") CommandeAdminForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        CommandeAdminDto current = null;
        try {
            current = commandeService.getOrders().stream()
                    .filter(order -> order.id().equals(id))
                    .findFirst()
                    .orElse(null);
            if (current == null) {
                bindingResult.reject("commande.introuvable", "La commande demandée n'existe plus.");
            } else if (!"EN_ATTENTE".equals(current.statut())) {
                bindingResult.reject("commande.non-modifiable",
                        "Seule une commande en attente peut être modifiée.");
            } else if (form.getStatut() != null
                    && !form.getStatut().equals(current.statut())
                    && !current.nextStatuses().contains(form.getStatut())) {
                bindingResult.rejectValue("statut", "commande.transition-invalide",
                        "Cette transition de statut n'est pas autorisée.");
            }
        } catch (RestClientResponseException exception) {
            redirectAttributes.addFlashAttribute("commandeErrorMessage", remoteOrderErrorMessage(exception));
            return "redirect:/commandes?editId=" + id + "#commande-form";
        } catch (ResourceAccessException exception) {
            redirectAttributes.addFlashAttribute("commandeErrorMessage", commandeUnavailableMessage());
            return "redirect:/commandes?editId=" + id + "#commande-form";
        } catch (IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("commandeErrorMessage", exception.getMessage());
            return "redirect:/commandes?editId=" + id + "#commande-form";
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("activePage", "commandes");
            model.addAttribute("editingOrder", current);
            model.addAttribute("commandeForm", form);
            model.addAttribute("commandeErrorMessage", validationMessage(bindingResult));
            populateOrders(model);
            populateCommandeFormOptions(model);
            model.addAttribute("commandeFormAction", "/commandes/" + id + "/modifier");
            model.addAttribute("commandeFormIsEdit", true);
            model.addAttribute("showOrderForm", true);
            return "commandes";
        }

        try {
            commandeService.update(id, toCommandeRequest(form));
            if (form.getStatut() != null && !form.getStatut().equals(current.statut())) {
                commandeService.updateStatus(id, form.getStatut());
            }
            redirectAttributes.addFlashAttribute(
                    "commandeSuccessMessage", "La commande #" + id + " a été modifiée.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("commandeErrorMessage", exception.getMessage());
        } catch (RestClientResponseException exception) {
            redirectAttributes.addFlashAttribute("commandeErrorMessage", remoteOrderErrorMessage(exception));
        } catch (ResourceAccessException exception) {
            redirectAttributes.addFlashAttribute("commandeErrorMessage", commandeUnavailableMessage());
        } catch (IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("commandeErrorMessage", exception.getMessage());
        }
        return "redirect:/commandes";
    }

    @PostMapping("/commandes/{id}/statut")
    public String updateCommandeStatus(
            @PathVariable Long id,
            @org.springframework.web.bind.annotation.RequestParam String statut,
            RedirectAttributes redirectAttributes) {
        try {
            commandeService.updateStatus(id, statut);
            redirectAttributes.addFlashAttribute(
                    "commandeSuccessMessage", "Le statut de la commande #" + id + " a été mis à jour.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("commandeErrorMessage", exception.getMessage());
        } catch (RestClientResponseException exception) {
            redirectAttributes.addFlashAttribute("commandeErrorMessage", remoteOrderErrorMessage(exception));
        } catch (ResourceAccessException exception) {
            redirectAttributes.addFlashAttribute("commandeErrorMessage", commandeUnavailableMessage());
        } catch (IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("commandeErrorMessage", exception.getMessage());
        }
        return "redirect:/commandes";
    }

    @PostMapping("/commandes/{id}/delete")
    public String deleteCommande(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            commandeService.delete(id);
            redirectAttributes.addFlashAttribute(
                    "commandeSuccessMessage", "La commande #" + id + " a été supprimée.");
        } catch (RestClientResponseException exception) {
            redirectAttributes.addFlashAttribute("commandeErrorMessage", remoteOrderErrorMessage(exception));
        } catch (ResourceAccessException exception) {
            redirectAttributes.addFlashAttribute("commandeErrorMessage", commandeUnavailableMessage());
        } catch (IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("commandeErrorMessage", exception.getMessage());
        }
        return "redirect:/commandes";
    }

    @GetMapping("/notifications")
    public String notifications(
            @RequestParam(required = false) String statut,
            @RequestParam(required = false) String search,
            Model model) {
        model.addAttribute("activePage", "notifications");
        populatePendingOrderCount(model);
        populateNotifications(model, statut, search);
        return "notifications";
    }

    public String createNotification(
            @Valid @ModelAttribute("notificationForm") NotificationAdminForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("activePage", "notifications");
            model.addAttribute("notificationErrorMessage", validationMessage(bindingResult));
            populatePendingOrderCount(model);
            List<NotificationAdminDto> notifications = notificationService.getAll();
            populateNotifications(model, null, null);
            model.addAttribute("notificationForm", form);
            model.addAttribute("notificationFormAction", "/notifications");
            model.addAttribute("notificationFormIsEdit", false);
            model.addAttribute("showNotificationForm", true);
            return "notifications";
        }
        try {
            notificationService.create(toNotificationRequest(form));
            redirectAttributes.addFlashAttribute(
                    "notificationSuccessMessage", "La notification a été créée avec succès.");
        } catch (RestClientResponseException exception) {
            redirectAttributes.addFlashAttribute(
                    "notificationErrorMessage", remoteNotificationErrorMessage(exception));
        } catch (ResourceAccessException exception) {
            redirectAttributes.addFlashAttribute(
                    "notificationErrorMessage", gatewayUnavailableMessage());
        } catch (IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("notificationErrorMessage", exception.getMessage());
        }
        return "redirect:/notifications";
    }

    public String updateNotification(
            @PathVariable String id,
            @Valid @ModelAttribute("notificationForm") NotificationAdminForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("activePage", "notifications");
            model.addAttribute("notificationErrorMessage", validationMessage(bindingResult));
            populatePendingOrderCount(model);
            List<NotificationAdminDto> notifications = notificationService.getAll();
            populateNotifications(model, null, null);
            model.addAttribute("editingNotification", notifications.stream()
                    .filter(notification -> notification.id().equals(id))
                    .findFirst()
                    .orElse(null));
            model.addAttribute("notificationForm", form);
            model.addAttribute("notificationFormAction", "/notifications/" + id + "/update");
            model.addAttribute("notificationFormIsEdit", true);
            model.addAttribute("showNotificationForm", true);
            return "notifications";
        }
        try {
            notificationService.update(id, toNotificationRequest(form));
            redirectAttributes.addFlashAttribute(
                    "notificationSuccessMessage", "La notification a été modifiée avec succès.");
        } catch (RestClientResponseException exception) {
            redirectAttributes.addFlashAttribute(
                    "notificationErrorMessage", remoteNotificationErrorMessage(exception));
        } catch (ResourceAccessException exception) {
            redirectAttributes.addFlashAttribute(
                    "notificationErrorMessage", gatewayUnavailableMessage());
        } catch (IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("notificationErrorMessage", exception.getMessage());
        }
        return "redirect:/notifications";
    }

    public String markNotificationRead(@PathVariable String id, RedirectAttributes redirectAttributes) {
        try {
            notificationService.markAsRead(id);
            redirectAttributes.addFlashAttribute(
                    "notificationSuccessMessage", "La notification a été marquée comme lue.");
        } catch (RestClientResponseException exception) {
            redirectAttributes.addFlashAttribute(
                    "notificationErrorMessage", remoteNotificationErrorMessage(exception));
        } catch (ResourceAccessException exception) {
            redirectAttributes.addFlashAttribute(
                    "notificationErrorMessage", gatewayUnavailableMessage());
        } catch (IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("notificationErrorMessage", exception.getMessage());
        }
        return "redirect:/notifications";
    }

    public String markAllNotificationsRead(RedirectAttributes redirectAttributes) {
        try {
            int updated = notificationService.markAllAsRead();
            redirectAttributes.addFlashAttribute(
                    "notificationSuccessMessage", updated + " notification(s) marquée(s) comme lue(s).");
        } catch (RestClientResponseException exception) {
            redirectAttributes.addFlashAttribute(
                    "notificationErrorMessage", remoteNotificationErrorMessage(exception));
        } catch (ResourceAccessException exception) {
            redirectAttributes.addFlashAttribute(
                    "notificationErrorMessage", gatewayUnavailableMessage());
        } catch (IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("notificationErrorMessage", exception.getMessage());
        }
        return "redirect:/notifications";
    }

    public String deleteNotification(@PathVariable String id, RedirectAttributes redirectAttributes) {
        try {
            notificationService.delete(id);
            redirectAttributes.addFlashAttribute(
                    "notificationSuccessMessage", "La notification a été supprimée.");
        } catch (RestClientResponseException exception) {
            redirectAttributes.addFlashAttribute(
                    "notificationErrorMessage", remoteNotificationErrorMessage(exception));
        } catch (ResourceAccessException exception) {
            redirectAttributes.addFlashAttribute(
                    "notificationErrorMessage", gatewayUnavailableMessage());
        } catch (IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("notificationErrorMessage", exception.getMessage());
        }
        return "redirect:/notifications";
    }

    public String deleteAllNotifications(RedirectAttributes redirectAttributes) {
        try {
            int deleted = notificationService.deleteAll();
            redirectAttributes.addFlashAttribute(
                    "notificationSuccessMessage", deleted + " notification(s) supprimée(s).");
        } catch (RestClientResponseException exception) {
            redirectAttributes.addFlashAttribute(
                    "notificationErrorMessage", remoteNotificationErrorMessage(exception));
        } catch (ResourceAccessException exception) {
            redirectAttributes.addFlashAttribute(
                    "notificationErrorMessage", gatewayUnavailableMessage());
        } catch (IllegalStateException exception) {
            redirectAttributes.addFlashAttribute("notificationErrorMessage", exception.getMessage());
        }
        return "redirect:/notifications";
    }

    @GetMapping("/menus")
    public String menus(
            @org.springframework.web.bind.annotation.RequestParam(required = false) Integer restaurantId,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String statut,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String search,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String selectedMenuId,
            Model model) {
        populateRestaurants(model);
        populateMenus(model, restaurantId, statut, search, selectedMenuId);
        model.addAttribute("menuPage", true);
        model.addAttribute("activePage", "menus");
        return "menus";
    }

    @GetMapping("/menus/{id}")
    public String menuDetails(@PathVariable String id) {
        return "redirect:/menus?selectedMenuId=" + id + "#menu-" + id;
    }

    @GetMapping("/menus/{id}/details")
    public String menuDetailsFragment(@PathVariable String id, Model model) {
        model.addAttribute("view", menuService.getMenuDetails(id));
        model.addAttribute("categories", menuService.getCategories());
        return "menu-details :: menuDetails";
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
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "0") int ordre,
            @org.springframework.web.bind.annotation.RequestParam(required = false) MultipartFile image,
            RedirectAttributes redirectAttributes) {
        return performMenuAction(
                () -> {
                    String menuId = menuService.createMenu(restaurantId, nom, description, statut, ordre);
                    if (image != null && !image.isEmpty()) {
                        menuService.uploadMenuImage(menuId, image);
                    }
                },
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
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "0") int ordre,
            @org.springframework.web.bind.annotation.RequestParam(required = false) MultipartFile image,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "false") boolean removeImage,
            RedirectAttributes redirectAttributes) {
        return performMenuAction(
                () -> {
                    menuService.updateMenu(id, restaurantId, nom, description, statut, ordre);
                    if (image != null && !image.isEmpty()) {
                        menuService.uploadMenuImage(id, image);
                    } else if (removeImage) {
                        menuService.deleteMenuImage(id);
                    }
                },
                "Menu modifié avec succès.",
                redirectAttributes,
                selectedMenuUrl(id));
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
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "0") int ordre,
            @org.springframework.web.bind.annotation.RequestParam(required = false) MultipartFile image,
            RedirectAttributes redirectAttributes) {
        return performMenuAction(
                () -> {
                    String platId = menuService.createPlat(
                            menuId, categorieIds, nom, description, prix, disponible, tempsPreparation, allergenes, ordre);
                    if (image != null && !image.isEmpty()) {
                        menuService.uploadPlatImage(platId, image);
                    }
                },
                "Plat créé avec succès.",
                redirectAttributes,
                selectedMenuUrl(menuId));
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
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "0") int ordre,
            @org.springframework.web.bind.annotation.RequestParam(required = false) MultipartFile image,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "false") boolean removeImage,
            RedirectAttributes redirectAttributes) {
        return performMenuAction(
                () -> {
                    menuService.updatePlat(
                            menuId, id, categorieIds, nom, description, prix, disponible,
                            tempsPreparation, allergenes, ordre);
                    if (image != null && !image.isEmpty()) {
                        menuService.uploadPlatImage(id, image);
                    } else if (removeImage) {
                        menuService.deletePlatImage(id);
                    }
                },
                "Plat modifié avec succès.",
                redirectAttributes,
                selectedMenuUrl(menuId));
    }

    @GetMapping("/menus/{id}/image")
    public ResponseEntity<byte[]> getMenuImage(@PathVariable String id) {
        return imageResponse(menuService.getMenuImage(id));
    }

    @GetMapping("/plats/{id}/image")
    public ResponseEntity<byte[]> getPlatImage(@PathVariable String id) {
        return imageResponse(menuService.getPlatImage(id));
    }

    private static ResponseEntity<byte[]> imageResponse(ResponseEntity<byte[]> image) {
        HttpHeaders headers = new HttpHeaders();
        if (image.getHeaders().getContentType() != null) {
            headers.setContentType(image.getHeaders().getContentType());
        }
        headers.set("X-Content-Type-Options", "nosniff");
        headers.setCacheControl("no-cache");
        return ResponseEntity.status(image.getStatusCode()).headers(headers).body(image.getBody());
    }

    @PostMapping("/menus/{menuId}/plats/{id}/delete")
    public String deletePlat(
            @PathVariable String menuId, @PathVariable String id, RedirectAttributes redirectAttributes) {
        return performMenuAction(
                () -> menuService.deletePlat(id),
                "Plat supprimé avec succès.",
                redirectAttributes,
                selectedMenuUrl(menuId));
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
        populateOrders(model);
    }

    private List<CommandeAdminDto> populateOrders(Model model) {
        try {
            List<CommandeAdminDto> orders = commandeService.getOrders();
            if (orders == null) {
                throw new IllegalStateException("Le Commande-Service n'a pas renvoyé la liste des commandes.");
            }
            List<CommandeAdminDto> sortedOrders = orders.stream()
                    .sorted(Comparator.comparing(
                            CommandeAdminDto::dateCommande,
                            Comparator.nullsLast(Comparator.reverseOrder())))
                    .toList();
            model.addAttribute("commandeServiceAvailable", true);
            model.addAttribute("orders", sortedOrders);
            model.addAttribute("recentOrders", sortedOrders.stream().limit(5).toList());
            model.addAttribute("totalOrderCount", sortedOrders.size());
            model.addAttribute("pendingOrderCount", countOrders(sortedOrders, "EN_ATTENTE"));
            model.addAttribute("acceptedOrderCount", countOrders(sortedOrders, "ACCEPTEE"));
            model.addAttribute("inProgressOrderCount", sortedOrders.stream()
                    .filter(order -> Set.of("EN_PREPARATION", "PRETE", "EN_LIVRAISON").contains(order.statut()))
                    .count());
            model.addAttribute("deliveredOrderCount", countOrders(sortedOrders, "LIVREE"));
            return sortedOrders;
        } catch (RestClientResponseException exception) {
            addEmptyOrderData(model);
            model.addAttribute("ordersLoadError", remoteOrderErrorMessage(exception));
        } catch (ResourceAccessException exception) {
            addEmptyOrderData(model);
            model.addAttribute("ordersLoadError",
                    "Impossible de joindre le Commande-Service sur l'URL configurée.");
        } catch (IllegalStateException exception) {
            addEmptyOrderData(model);
            model.addAttribute("ordersLoadError", exception.getMessage());
        }
        return List.of();
    }

    private void populatePendingOrderCount(Model model) {
        try {
            model.addAttribute("pendingOrderCount",
                    countOrders(commandeService.getOrders(), "EN_ATTENTE"));
        } catch (RestClientResponseException | ResourceAccessException | IllegalStateException exception) {
            model.addAttribute("pendingOrderCount", 0);
        }
    }

    private static long countOrders(List<CommandeAdminDto> orders, String status) {
        return orders == null ? 0 : orders.stream().filter(order -> status.equals(order.statut())).count();
    }

    private static void addEmptyOrderData(Model model) {
        model.addAttribute("commandeServiceAvailable", false);
        model.addAttribute("orders", List.of());
        model.addAttribute("recentOrders", List.of());
        model.addAttribute("totalOrderCount", 0);
        model.addAttribute("pendingOrderCount", 0);
        model.addAttribute("acceptedOrderCount", 0);
        model.addAttribute("inProgressOrderCount", 0);
        model.addAttribute("deliveredOrderCount", 0);
    }

    private void populateNotifications(Model model, String selectedStatus, String searchTerm) {
        try {
            List<NotificationAdminDto> notifications = notificationService.getAll();
            if (notifications == null) {
                throw new IllegalStateException(
                        "Le Notification-Service n'a pas renvoyé la liste des notifications.");
            }
            Map<Long, NotificationAdminDto> notificationByOrder = notifications.stream()
                    .filter(notification -> notification.orderId() != null)
                    .collect(Collectors.toMap(
                            NotificationAdminDto::orderId,
                            notification -> notification,
                            (first, latest) -> latest));
            List<TrackedCommandeAdminDto> trackedOrders = commandeService.getOrders().stream()
                    .filter(order -> notificationByOrder.containsKey(order.id()))
                    .map(order -> {
                        NotificationAdminDto notification = notificationByOrder.get(order.id());
                        return new TrackedCommandeAdminDto(
                                order.id(),
                                order.clientId(),
                                order.restaurantId(),
                                notification.statutCommande() == null
                                        ? order.statut()
                                        : notification.statutCommande(),
                                notification.updatedAt() == null
                                        ? notification.dateCreation()
                                        : notification.updatedAt());
                    })
                    .sorted(Comparator.comparing(
                            TrackedCommandeAdminDto::updatedAt,
                            Comparator.nullsLast(Comparator.reverseOrder())))
                    .toList();
            String query = searchTerm == null ? "" : searchTerm.trim();
            String status = selectedStatus == null ? "" : selectedStatus;
            List<TrackedCommandeAdminDto> visibleOrders = trackedOrders.stream()
                    .filter(order -> status.isBlank() || status.equals(order.statutCommande()))
                    .filter(order -> query.isBlank() || String.valueOf(order.orderId()).contains(query))
                    .toList();
            model.addAttribute("trackedOrders", visibleOrders);
            model.addAttribute("statusFilter", status);
            model.addAttribute("searchTerm", query);
            model.addAttribute("orderStatuses", List.of(
                    "EN_ATTENTE", "ACCEPTEE", "EN_PREPARATION", "PRETE",
                    "EN_LIVRAISON", "LIVREE", "ANNULEE"));
            model.addAttribute("notificationServiceAvailable", true);
            model.addAttribute("trackedOrderCount", trackedOrders.size());
            model.addAttribute("inProgressCount", trackedOrders.stream()
                    .filter(order -> Set.of("ACCEPTEE", "EN_PREPARATION", "PRETE", "EN_LIVRAISON")
                            .contains(order.statutCommande()))
                    .count());
            model.addAttribute("deliveredCount", countTrackedOrders(trackedOrders, "LIVREE"));
            model.addAttribute("cancelledCount", countTrackedOrders(trackedOrders, "ANNULEE"));
        } catch (RestClientResponseException exception) {
            addEmptyNotificationData(model);
            model.addAttribute("notificationLoadError", remoteNotificationErrorMessage(exception));
        } catch (ResourceAccessException exception) {
            addEmptyNotificationData(model);
            model.addAttribute("notificationLoadError", gatewayUnavailableMessage());
        } catch (IllegalStateException exception) {
            addEmptyNotificationData(model);
            model.addAttribute("notificationLoadError", exception.getMessage());
        }
    }

    private static long countTrackedOrders(List<TrackedCommandeAdminDto> orders, String status) {
        return orders.stream().filter(order -> status.equals(order.statutCommande())).count();
    }

    private void populateCommandeFormOptions(Model model) {
        model.addAttribute("orderRestaurants", List.of());
        model.addAttribute("orderPlats", List.of());
        model.addAttribute("orderFormOptionsAvailable", false);
        model.addAttribute("orderFormCanSubmit", false);
        try {
            List<RestaurantSummary> restaurants = restaurantService.getRestaurants().stream()
                    .filter(RestaurantSummary::disponible)
                    .toList();
            List<CommandePlatOptionAdminDto> products = new ArrayList<>();
            List<MenuAdminDto> menus = menuService.getMenus(null, null, null);
            for (MenuAdminDto menu : menus) {
                if (!"ACTIF".equals(menu.statut()) || menu.id() == null) continue;
                List<CategorieAdminDto> categories = menuService.getMenuDetails(menu.id()).categories();
                if (categories == null) continue;
                for (CategorieAdminDto category : categories) {
                    if (category.plats() == null) continue;
                    for (PlatAdminDto plat : category.plats()) {
                        if (!plat.disponible() || !Double.isFinite(plat.prix()) || plat.prix() <= 0) continue;
                        products.add(new CommandePlatOptionAdminDto(
                                menu.restaurantId(),
                                menu.id(),
                                menu.nom(),
                                plat.id(),
                                plat.nom(),
                                new BigDecimal(Double.toString(plat.prix()))
                                        .setScale(3, java.math.RoundingMode.HALF_UP)));
                    }
                }
            }
            boolean commandServiceAvailable =
                    Boolean.TRUE.equals(model.asMap().get("commandeServiceAvailable"));
            model.addAttribute("orderRestaurants", restaurants);
            model.addAttribute("orderPlats", products);
            model.addAttribute("orderFormOptionsAvailable", true);
            model.addAttribute("orderFormCanSubmit",
                    commandServiceAvailable && !restaurants.isEmpty() && !products.isEmpty());
            if (restaurants.isEmpty()) {
                model.addAttribute("orderFormOptionsError", "Aucun restaurant ouvert n'est disponible.");
            } else if (products.isEmpty()) {
                model.addAttribute("orderFormOptionsError", "Aucun plat disponible dans les menus actifs.");
            }
        } catch (RestClientResponseException exception) {
            model.addAttribute("orderFormOptionsError",
                    "Impossible de charger les restaurants ou les plats (HTTP "
                            + exception.getStatusCode().value() + ").");
        } catch (ResourceAccessException exception) {
            model.addAttribute("orderFormOptionsError",
                    "Impossible de joindre le Restaurant-Service ou le Menu-Service.");
        } catch (IllegalStateException exception) {
            model.addAttribute("orderFormOptionsError", exception.getMessage());
        }
    }

    private static void addEmptyNotificationData(Model model) {
        model.addAttribute("notificationServiceAvailable", false);
        model.addAttribute("trackedOrders", List.of());
        model.addAttribute("trackedOrderCount", 0);
        model.addAttribute("inProgressCount", 0);
        model.addAttribute("deliveredCount", 0);
        model.addAttribute("cancelledCount", 0);
    }

    private static CommandeRequestAdminDto toCommandeRequest(CommandeAdminForm form) {
        BigDecimal deliveryFee = "LIVRAISON".equals(form.getMode())
                ? new BigDecimal("3.00")
                : BigDecimal.ZERO.setScale(2);
        List<LigneCommandeRequestAdminDto> lines = form.getLignesCommande().stream()
                .map(line -> new LigneCommandeRequestAdminDto(line.getPlatId(), line.getQuantite()))
                .toList();
        return new CommandeRequestAdminDto(
                form.getClientId().trim(),
                form.getRestaurantId(),
                form.getMode(),
                form.getAdresseLivraison() == null ? null : form.getAdresseLivraison().trim(),
                deliveryFee,
                lines);
    }

    private static NotificationRequestAdminDto toNotificationRequest(NotificationAdminForm form) {
        return new NotificationRequestAdminDto(
                form.getUserId().trim(),
                form.getType().trim(),
                blankToNull(form.getTitre()),
                form.getMessage().trim(),
                blankToNull(form.getReferenceId()));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String validationMessage(BindingResult bindingResult) {
        return bindingResult.getAllErrors().stream()
                .map(error -> error.getDefaultMessage())
                .filter(Objects::nonNull)
                .distinct()
                .reduce((first, second) -> first + " " + second)
                .orElse("Vérifiez les champs du formulaire.");
    }

    private static String remoteOrderErrorMessage(RestClientResponseException exception) {
        if (exception.getStatusCode().value() == 401 || exception.getStatusCode().value() == 403) {
            return "Accès refusé par le Commande-Service. Vérifiez la session et le rôle ADMIN.";
        }
        return "Le Commande-Service a refusé la requête (HTTP "
                + exception.getStatusCode().value() + "). Réessayez plus tard.";
    }

    private static String remoteNotificationErrorMessage(RestClientResponseException exception) {
        if (exception.getStatusCode().value() == 401 || exception.getStatusCode().value() == 403) {
            return "Accès refusé par le Notification-Service. Vérifiez la session et le rôle ADMIN.";
        }
        return "Le Notification-Service a refusé la requête (HTTP "
                + exception.getStatusCode().value() + "). Réessayez plus tard.";
    }

    private void populateMenus(Model model) {
        populateMenus(model, null, null, null, null);
    }

    private void populateMenus(
            Model model,
            Integer restaurantId,
            String statut,
            String search,
            String selectedMenuId) {
        try {
            var menus = menuService.getMenus(restaurantId, statut, search);
            List<com.yallafood.admindashboard.dto.MenuAdminView> menuViews = menus.stream()
                    .map(menu -> new com.yallafood.admindashboard.dto.MenuAdminView(menu, List.of()))
                    .collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new));
            model.addAttribute("menuViews", menuViews);
            model.addAttribute("menuTotalElements", menus.size());
            model.addAttribute("selectedMenuId", selectedMenuId == null ? "" : selectedMenuId);
            model.addAttribute("selectedRestaurantId", restaurantId);
            model.addAttribute("selectedMenuStatus", statut == null ? "" : statut);
            model.addAttribute("menuSearch", search == null ? "" : search);
            model.addAttribute("categories", menuService.getCategories());
        } catch (ResourceAccessException exception) {
            model.addAttribute("menuViews", List.of());
            model.addAttribute("menuTotalElements", 0);
            model.addAttribute("selectedMenuId", selectedMenuId == null ? "" : selectedMenuId);
            model.addAttribute("selectedRestaurantId", restaurantId);
            model.addAttribute("selectedMenuStatus", statut == null ? "" : statut);
            model.addAttribute("menuSearch", search == null ? "" : search);
            model.addAttribute("categories", List.of());
            model.addAttribute("menuLoadError", "Impossible de joindre l'API Gateway ou le Menu-Service.");
        } catch (RestClientResponseException exception) {
            model.addAttribute("menuViews", List.of());
            model.addAttribute("menuTotalElements", 0);
            model.addAttribute("selectedMenuId", selectedMenuId == null ? "" : selectedMenuId);
            model.addAttribute("selectedRestaurantId", restaurantId);
            model.addAttribute("selectedMenuStatus", statut == null ? "" : statut);
            model.addAttribute("menuSearch", search == null ? "" : search);
            model.addAttribute("categories", List.of());
            model.addAttribute("menuLoadError", "Le Menu-Service a refusé la lecture des menus (HTTP "
                    + exception.getStatusCode().value() + "). Vérifiez ses rôles et sa disponibilité.");
        }
    }

    private static String selectedMenuUrl(String menuId) {
        return "/menus?selectedMenuId=" + menuId + "#menu-" + menuId;
    }

    private String performMenuAction(
            Runnable action, String successMessage, RedirectAttributes redirectAttributes) {
        return performMenuAction(action, successMessage, redirectAttributes, "/menus");
    }

    private String performMenuAction(
            Runnable action,
            String successMessage,
            RedirectAttributes redirectAttributes,
            String redirectUrl) {
        try {
            action.run();
            redirectAttributes.addFlashAttribute("menuSuccessMessage", successMessage);
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode() == HttpStatus.CONFLICT) {
                redirectAttributes.addFlashAttribute(
                        "menuError",
                        "Cette catégorie est utilisée par des plats. Retirez-la d'abord des plats avant de la supprimer.");
                return "redirect:" + redirectUrl;
            }
            String message;
            if (exception.getStatusCode() == HttpStatus.NOT_FOUND) {
                message = "La ressource demandée n'existe plus.";
            } else if (exception.getStatusCode() == HttpStatus.PAYLOAD_TOO_LARGE) {
                message = "L'image dépasse la taille maximale autorisée de 5 Mo.";
            } else if (exception.getStatusCode() == HttpStatus.UNSUPPORTED_MEDIA_TYPE) {
                message = "Format d'image invalide. Utilisez JPEG, PNG ou WebP.";
            } else {
                message = "Le Menu-Service a refusé l'opération (HTTP "
                        + exception.getStatusCode().value()
                        + "). Vérifiez les champs obligatoires et les catégories sélectionnées.";
            }
            redirectAttributes.addFlashAttribute("menuError", message);
        } catch (ResourceAccessException exception) {
            redirectAttributes.addFlashAttribute(
                    "menuError", "Impossible de joindre l'API Gateway ou le Menu-Service.");
        }
        return "redirect:" + redirectUrl;
    }

    private static String gatewayUnavailableMessage() {
        return "Impossible de joindre l'API Gateway. Vérifiez qu'elle est démarrée sur le port configuré.";
    }

    private static String commandeUnavailableMessage() {
        return "Impossible de joindre le Commande-Service à l'adresse configurée.";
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
