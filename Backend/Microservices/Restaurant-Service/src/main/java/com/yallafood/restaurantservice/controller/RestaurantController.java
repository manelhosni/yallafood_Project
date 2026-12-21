package com.yallafood.restaurantservice.controller;

import com.yallafood.restaurantservice.dto.RestaurantRequest;
import com.yallafood.restaurantservice.dto.RestaurantResponse;
import com.yallafood.restaurantservice.RestaurantAvailability;
import com.yallafood.restaurantservice.entity.Restaurant;
import com.yallafood.restaurantservice.entity.Restaurateur;
import com.yallafood.restaurantservice.messaging.RestaurantEventPublisher;
import com.yallafood.restaurantservice.repository.RestaurantRepository;
import com.yallafood.restaurantservice.repository.RestaurateurRepository;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import java.util.List;

@RestController
@RequestMapping("/restaurants")
public class RestaurantController {

    private final RestaurantRepository restaurantRepository;
    private final RestaurateurRepository restaurateurRepository;
    private final RestaurantEventPublisher eventPublisher;

    @Value("${server.port}")
    private String port;

    public RestaurantController(
            RestaurantRepository restaurantRepository,
            RestaurateurRepository restaurateurRepository,
            RestaurantEventPublisher eventPublisher) {
        this.restaurantRepository = restaurantRepository;
        this.restaurateurRepository = restaurateurRepository;
        this.eventPublisher = eventPublisher;
    }

    @GetMapping("/test")
    public String tester() {
        return "Restaurant-Service fonctionne correctement sur le port : " + port;
    }

    @GetMapping("/status")
    public java.util.Map<String, String> status() {
        return java.util.Map.of("service", "RESTAURANT-SERVICE", "port", port, "status", "UP");
    }

    @GetMapping
    public List<RestaurantResponse> getAll() {
        return restaurantRepository.findAll().stream().map(RestaurantController::toResponse).toList();
    }

    @GetMapping("/mine")
    public List<RestaurantResponse> getMine(@AuthenticationPrincipal Jwt jwt) {
        String email = jwt.getClaimAsString("email");
        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "L’adresse e-mail du restaurateur est absente.");
        }
        return restaurantRepository.findAllByRestaurateurEmailIgnoreCase(email).stream()
                .map(RestaurantController::toResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public RestaurantResponse getById(@PathVariable Integer id) {
        return toResponse(findById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RestaurantResponse create(@Valid @RequestBody RestaurantRequest request) {
        Restaurateur restaurateur = findRestaurateur(request.idRestaurateur());
        Restaurant restaurant = new Restaurant(
                request.nom(), request.adresse(), request.telephone(),
                request.horaireOuverture(), request.horaireFermeture(), restaurateur);
        Restaurant savedRestaurant = restaurantRepository.save(restaurant);
        eventPublisher.publish("restaurant.created", eventMessage("restaurant.created", savedRestaurant));
        return toResponse(savedRestaurant);
    }

    @PutMapping("/{id}")
    public RestaurantResponse update(
            @PathVariable Integer id, @Valid @RequestBody RestaurantRequest request) {
        Restaurant restaurant = findById(id);
        restaurant.setNom(request.nom());
        restaurant.setAdresse(request.adresse());
        restaurant.setTelephone(request.telephone());
        restaurant.setHoraireOuverture(request.horaireOuverture());
        restaurant.setHoraireFermeture(request.horaireFermeture());
        restaurant.setRestaurateur(findRestaurateur(request.idRestaurateur()));
        Restaurant updatedRestaurant = restaurantRepository.save(restaurant);
        eventPublisher.publish("restaurant.updated", eventMessage("restaurant.updated", updatedRestaurant));
        return toResponse(updatedRestaurant);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Integer id) {
        Restaurant restaurant = findById(id);
        String message = eventMessage("restaurant.deleted", restaurant);
        restaurantRepository.delete(restaurant);
        eventPublisher.publish("restaurant.deleted", message);
    }

    private Restaurant findById(Integer id) {
        return restaurantRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant introuvable : " + id));
    }

    private Restaurateur findRestaurateur(Integer id) {
        return restaurateurRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurateur introuvable : " + id));
    }

    private static RestaurantResponse toResponse(Restaurant restaurant) {
        return new RestaurantResponse(
                restaurant.getId(), restaurant.getNom(), restaurant.getAdresse(),
                restaurant.getTelephone(), restaurant.getHoraireOuverture(),
                restaurant.getHoraireFermeture(), restaurant.getRestaurateur().getId(),
                RestaurantAvailability.isOpen(
                        restaurant.getHoraireOuverture(), restaurant.getHoraireFermeture()));
    }

    private static String eventMessage(String event, Restaurant restaurant) {
        return event + ": " + restaurant.getNom() + " (id=" + restaurant.getId() + ")";
    }
}
