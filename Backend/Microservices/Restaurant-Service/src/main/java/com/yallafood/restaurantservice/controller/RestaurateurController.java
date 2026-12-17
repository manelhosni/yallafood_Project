package com.yallafood.restaurantservice.controller;

import com.yallafood.restaurantservice.dto.RestaurateurRequest;
import com.yallafood.restaurantservice.dto.RestaurateurResponse;
import com.yallafood.restaurantservice.entity.Restaurateur;
import com.yallafood.restaurantservice.repository.RestaurateurRepository;
import jakarta.validation.Valid;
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

import java.util.List;

@RestController
@RequestMapping("/restaurateurs")
public class RestaurateurController {

    private final RestaurateurRepository repository;

    public RestaurateurController(RestaurateurRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<RestaurateurResponse> getAll() {
        return repository.findAll().stream().map(RestaurateurController::toResponse).toList();
    }

    @GetMapping("/{id}")
    public RestaurateurResponse getById(@PathVariable Integer id) {
        return toResponse(findById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RestaurateurResponse create(@Valid @RequestBody RestaurateurRequest request) {
        Restaurateur restaurateur = new Restaurateur(
                request.nom(), request.prenom(), request.email(), request.telephone());
        return toResponse(repository.save(restaurateur));
    }

    @PutMapping("/{id}")
    public RestaurateurResponse update(
            @PathVariable Integer id, @Valid @RequestBody RestaurateurRequest request) {
        Restaurateur restaurateur = findById(id);
        restaurateur.setNom(request.nom());
        restaurateur.setPrenom(request.prenom());
        restaurateur.setEmail(request.email());
        restaurateur.setTelephone(request.telephone());
        return toResponse(repository.save(restaurateur));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Integer id) {
        repository.delete(findById(id));
    }

    private Restaurateur findById(Integer id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurateur introuvable : " + id));
    }

    private static RestaurateurResponse toResponse(Restaurateur restaurateur) {
        return new RestaurateurResponse(
                restaurateur.getId(), restaurateur.getNom(), restaurateur.getPrenom(),
                restaurateur.getEmail(), restaurateur.getTelephone());
    }
}
