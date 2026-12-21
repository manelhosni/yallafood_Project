package com.yallafood.commandeservice.controller;

import com.yallafood.commandeservice.dto.CommandeValidationRequest;
import com.yallafood.commandeservice.dto.CommandeValidationResponse;
import com.yallafood.commandeservice.dto.AsyncEventResponse;
import com.yallafood.commandeservice.dto.CommandeRequest;
import com.yallafood.commandeservice.dto.CommandeResponse;
import com.yallafood.commandeservice.dto.CommandeStatutRequest;
import com.yallafood.commandeservice.service.CommandeCommunicationService;
import com.yallafood.commandeservice.service.CommandeManagementService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
public class CommandeController {

    private final CommandeCommunicationService communicationService;
    private final CommandeManagementService managementService;

    public CommandeController(
            CommandeCommunicationService communicationService,
            CommandeManagementService managementService) {
        this.communicationService = communicationService;
        this.managementService = managementService;
    }

    @Value("${server.port}")
    private String port;

    @GetMapping("/commandes/test")
    public String tester() {
        return "Commande-Service fonctionne correctement sur le port : " + port;
    }

    @GetMapping("/commandes/validation")
    public CommandeValidationResponse validate(
            @RequestParam Integer restaurantId, @RequestParam String menuId) {
        return communicationService.validate(new CommandeValidationRequest(restaurantId, menuId));
    }

    @PostMapping("/commandes/validation/async")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public AsyncEventResponse validateAndPublish(@Valid @RequestBody CommandeValidationRequest request) {
        communicationService.validateAndPublish(request);
        return new AsyncEventResponse(
                "commande.validated",
                "ACCEPTED",
                "La commande a été validée et transmise aux services abonnés.");
    }

    @PostMapping("/commandes")
    @Operation(summary = "Créer une commande")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Commande créée"),
            @ApiResponse(responseCode = "400", description = "Données invalides"),
            @ApiResponse(responseCode = "404", description = "Restaurant ou plat introuvable"),
            @ApiResponse(responseCode = "409", description = "Référence ou règle métier en conflit")
    })
    public ResponseEntity<CommandeResponse> creer(
            @Valid @RequestBody CommandeRequest request,
            @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
            Authentication authentication) {
        CommandeResponse commande = managementService.creer(
                request, authentication.getName(), hasRole(authentication, "ADMIN"), idempotencyKey);
        return ResponseEntity.created(URI.create("/commandes/" + commande.id())).body(commande);
    }

    @GetMapping("/commandes")
    @Operation(summary = "Lister toutes les commandes (ADMIN)")
    public List<CommandeResponse> toutes() {
        return managementService.toutes();
    }

    @GetMapping("/commandes/{id}")
    @Operation(summary = "Récupérer une commande par ID")
    public CommandeResponse parId(@PathVariable Long id, Authentication authentication) {
        Set<String> authorities = authentication.getAuthorities().stream()
                .map(grantedAuthority -> grantedAuthority.getAuthority())
                .collect(Collectors.toSet());
        return managementService.parId(
                id, authentication.getName(), email(authentication), authorities);
    }

    @GetMapping("/commandes/client/{clientId}")
    @Operation(summary = "Lister les commandes d'un client")
    public List<CommandeResponse> parClient(
            @PathVariable String clientId, Authentication authentication) {
        return managementService.parClient(
                clientId, authentication.getName(), hasRole(authentication, "ADMIN"));
    }

    @GetMapping("/commandes/restaurateur")
    @Operation(summary = "Lister les commandes des restaurants du restaurateur connecté")
    public List<CommandeResponse> parRestaurateur(Authentication authentication) {
        Object principal = authentication.getPrincipal();
        String email = principal instanceof Jwt jwt ? jwt.getClaimAsString("email") : null;
        return managementService.parRestaurateur(email);
    }

    @PutMapping("/commandes/{id}")
    @Operation(summary = "Modifier une commande en attente")
    public CommandeResponse modifier(
            @PathVariable Long id,
            @Valid @RequestBody CommandeRequest request,
            Authentication authentication) {
        return managementService.modifier(
                id, request, authentication.getName(), hasRole(authentication, "ADMIN"));
    }

    @DeleteMapping("/commandes/{id}")
    @Operation(summary = "Supprimer une commande en attente")
    @ApiResponse(responseCode = "204", description = "Commande supprimée")
    public ResponseEntity<Void> supprimer(@PathVariable Long id, Authentication authentication) {
        managementService.supprimer(
                id, authentication.getName(), hasRole(authentication, "ADMIN"));
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/commandes/{id}/statut")
    @Operation(summary = "Faire évoluer le statut d'une commande")
    public CommandeResponse modifierStatut(
            @PathVariable Long id,
            @Valid @RequestBody CommandeStatutRequest request,
            Authentication authentication) {
        Set<String> authorities = authentication.getAuthorities().stream()
                .map(grantedAuthority -> grantedAuthority.getAuthority())
                .collect(Collectors.toSet());
        return managementService.modifierStatut(
                id, request.statut(), authentication.getName(), email(authentication), authorities);
    }

    private String email(Authentication authentication) {
        Object principal = authentication.getPrincipal();
        return principal instanceof Jwt jwt ? jwt.getClaimAsString("email") : null;
    }

    private boolean hasRole(Authentication authentication, String role) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_" + role));
    }
}
