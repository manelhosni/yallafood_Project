package com.yallafood.admindashboard;

import com.yallafood.admindashboard.dto.RestaurantForm;
import com.yallafood.admindashboard.dto.RestaurateurForm;
import com.yallafood.admindashboard.service.RestaurantAdminService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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

    public DashboardController(RestaurantAdminService restaurantService) {
        this.restaurantService = restaurantService;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        populateRestaurants(model);
        model.addAttribute("restaurantForm", new RestaurantForm());
        model.addAttribute("restaurantFormAction", "/restaurants");
        model.addAttribute("restaurateurForm", new RestaurateurForm());
        return "dashboard";
    }

    @GetMapping("/restaurants")
    public String restaurants() {
        return "redirect:/#restaurants";
    }

    @PostMapping("/restaurateurs")
    public String createRestaurateur(
            @Valid @ModelAttribute("restaurateurForm") RestaurateurForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            populateRestaurants(model);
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
            model.addAttribute("restaurantForm", new RestaurantForm());
            model.addAttribute("restaurantFormAction", "/restaurants");
            model.addAttribute("restaurateurError", restaurateurErrorMessage(exception));
            return "dashboard";
        } catch (ResourceAccessException exception) {
            populateRestaurants(model);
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
            model.addAttribute("restaurantError", remoteErrorMessage(exception));
            model.addAttribute("restaurateurForm", new RestaurateurForm());
            return "dashboard";
        } catch (ResourceAccessException exception) {
            populateRestaurants(model);
            model.addAttribute("restaurantError", gatewayUnavailableMessage());
            model.addAttribute("restaurateurForm", new RestaurateurForm());
            return "dashboard";
        }
    }

    @GetMapping("/restaurants/{id}/edit")
    public String editRestaurant(@PathVariable Integer id, Model model, RedirectAttributes redirectAttributes) {
        try {
            populateRestaurants(model);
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
