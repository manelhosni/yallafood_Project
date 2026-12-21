package com.yallafood.commandeservice.service;

import com.yallafood.commandeservice.client.MenuClient;
import com.yallafood.commandeservice.client.RestaurantClient;
import com.yallafood.commandeservice.dto.CommandeRequest;
import com.yallafood.commandeservice.dto.CommandeResponse;
import com.yallafood.commandeservice.dto.LigneCommandeRequest;
import com.yallafood.commandeservice.dto.LigneCommandeResponse;
import com.yallafood.commandeservice.dto.MenuResponse;
import com.yallafood.commandeservice.dto.MenuListResponse;
import com.yallafood.commandeservice.dto.PlatResponse;
import com.yallafood.commandeservice.dto.RestaurantResponse;
import com.yallafood.commandeservice.entity.Commande;
import com.yallafood.commandeservice.entity.LigneCommande;
import com.yallafood.commandeservice.entity.ModeCommande;
import com.yallafood.commandeservice.entity.StatutCommande;
import com.yallafood.commandeservice.exception.CommandeConflictException;
import com.yallafood.commandeservice.exception.CommandeNotFoundException;
import com.yallafood.commandeservice.messaging.CommandeLifecycleEvent;
import com.yallafood.commandeservice.messaging.CommandeDeletedEvent;
import com.yallafood.commandeservice.messaging.CommandeValidatedEvent;
import com.yallafood.commandeservice.repository.CommandeRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class CommandeManagementService {

    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private static final BigDecimal DELIVERY_FEE = new BigDecimal("3.00");

    private final CommandeRepository commandeRepository;
    private final RestaurantClient restaurantClient;
    private final MenuClient menuClient;
    private final ApplicationEventPublisher applicationEventPublisher;

    public CommandeManagementService(
            CommandeRepository commandeRepository,
            RestaurantClient restaurantClient,
            MenuClient menuClient,
            ApplicationEventPublisher applicationEventPublisher) {
        this.commandeRepository = commandeRepository;
        this.restaurantClient = restaurantClient;
        this.menuClient = menuClient;
        this.applicationEventPublisher = applicationEventPublisher;
    }

    @Transactional
    public CommandeResponse creer(
            CommandeRequest request, String actorId, boolean admin, String idempotencyKey) {
        verifierClient(request.clientId(), actorId, admin);
        if (idempotencyKey != null) {
            if (!idempotencyKey.matches(
                    "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-4[0-9a-fA-F]{3}-[89aAbB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}")) {
                throw badRequest("La clé d’idempotence est invalide.");
            }
            Commande existing = commandeRepository.findByIdempotencyKey(idempotencyKey).orElse(null);
            if (existing != null) {
                if (!Objects.equals(existing.getClientId(), request.clientId())) {
                    throw new AccessDeniedException("Cette clé d’idempotence appartient à un autre compte.");
                }
                return toResponse(existing);
            }
        }
        Commande commande = construire(request, StatutCommande.EN_ATTENTE, Instant.now());
        commande.setIdempotencyKey(idempotencyKey);
        Commande saved = commandeRepository.save(commande);
        applicationEventPublisher.publishEvent(new CommandeLifecycleEvent(
                saved.getId(), saved.getClientId(), saved.getRestaurantId(), saved.getStatut()));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<CommandeResponse> toutes() {
        return commandeRepository.findAll(Sort.by(Sort.Direction.DESC, "dateCommande"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CommandeResponse parId(Long id, String actorId, String actorEmail, Set<String> authorities) {
        Commande commande = commandeRepository.findById(id).orElseThrow(() -> new CommandeNotFoundException(id));
        if (authorities.contains("ROLE_ADMIN")) {
            return toResponse(commande);
        }
        if (authorities.contains("ROLE_CLIENT")) {
            if (!Objects.equals(commande.getClientId(), actorId)) {
                throw new CommandeNotFoundException(id);
            }
            return toResponse(commande);
        }
        if (authorities.contains("ROLE_RESTAURATEUR")) {
            verifierProprietaireRestaurant(commande.getRestaurantId(), actorEmail);
            return toResponse(commande);
        }
        throw new AccessDeniedException("Rôle non autorisé à consulter cette commande.");
    }

    @Transactional(readOnly = true)
    public List<CommandeResponse> parClient(String clientId, String actorId, boolean admin) {
        verifierClient(clientId, actorId, admin);
        return commandeRepository.findAllByClientIdOrderByDateCommandeDesc(clientId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CommandeResponse> parRestaurateur(String email) {
        List<Integer> restaurantIds = restaurantsDuRestaurateur(email).stream()
                .map(RestaurantResponse::id)
                .toList();
        if (restaurantIds.isEmpty()) {
            return List.of();
        }
        return commandeRepository.findAllByRestaurantIdInOrderByDateCommandeDesc(restaurantIds)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public CommandeResponse modifier(Long id, CommandeRequest request, String actorId, boolean admin) {
        Commande commande = trouverAccessible(id, actorId, admin);
        if (commande.getStatut() != StatutCommande.EN_ATTENTE) {
            throw new CommandeConflictException("Une commande ne peut être modifiée que lorsqu'elle est en attente.");
        }
        if (!admin && !Objects.equals(commande.getClientId(), request.clientId())) {
            throw new AccessDeniedException("Un client ne peut pas transférer sa commande à un autre compte.");
        }
        verifierClient(request.clientId(), actorId, admin);
        appliquer(commande, request);
        return toResponse(commandeRepository.save(commande));
    }

    @Transactional
    public void supprimer(Long id, String actorId, boolean admin) {
        Commande commande = trouverAccessible(id, actorId, admin);
        if (commande.getStatut() != StatutCommande.EN_ATTENTE) {
            throw new CommandeConflictException("Seule une commande en attente peut être supprimée.");
        }
        commandeRepository.delete(commande);
        applicationEventPublisher.publishEvent(new CommandeDeletedEvent(id));
    }

    @Transactional
    public CommandeResponse modifierStatut(
            Long id, StatutCommande nouveauStatut, String actorId, String actorEmail,
            Set<String> authorities) {
        Commande commande = commandeRepository.findById(id).orElseThrow(() -> new CommandeNotFoundException(id));
        boolean admin = authorities.contains("ROLE_ADMIN");
        verifierDroitsStatut(commande, nouveauStatut, actorId, actorEmail, authorities, admin);
        if (!commande.getStatut().peutEvoluerVers(nouveauStatut)) {
            throw new CommandeConflictException(
                    "Transition de statut interdite : " + commande.getStatut() + " -> " + nouveauStatut + ".");
        }

        commande.setStatut(nouveauStatut);
        Commande saved = commandeRepository.save(commande);
        if (nouveauStatut == StatutCommande.ACCEPTEE) {
            List<String> platIds = saved.getLignesCommande().stream()
                    .map(LigneCommande::getPlatId)
                    .toList();
            applicationEventPublisher.publishEvent(
                    new CommandeValidatedEvent(
                            saved.getId(), saved.getClientId(), saved.getRestaurantId(), platIds));
        } else {
            applicationEventPublisher.publishEvent(new CommandeLifecycleEvent(
                    saved.getId(), saved.getClientId(), saved.getRestaurantId(), saved.getStatut()));
        }
        return toResponse(saved);
    }

    private Commande construire(CommandeRequest request, StatutCommande statut, Instant dateCommande) {
        ValuedLines valuedLines = validerEtCalculer(request);
        Commande commande = new Commande(
                request.clientId(),
                request.restaurantId(),
                request.mode(),
                adresse(request),
                fraisLivraison(request.mode()),
                valuedLines.total(),
                dateCommande,
                statut);
        valuedLines.lines().forEach(commande::ajouterLigne);
        return commande;
    }

    private void appliquer(Commande commande, CommandeRequest request) {
        ValuedLines valuedLines = validerEtCalculer(request);
        commande.setClientId(request.clientId());
        commande.setRestaurantId(request.restaurantId());
        commande.setMode(request.mode());
        commande.setAdresseLivraison(adresse(request));
        commande.setFraisLivraison(fraisLivraison(request.mode()));
        commande.setMontantTotal(valuedLines.total());
        commande.viderLignes();
        valuedLines.lines().forEach(commande::ajouterLigne);
    }

    private ValuedLines validerEtCalculer(CommandeRequest request) {
        if (request.mode() == null) {
            throw badRequest("Le mode de commande est obligatoire.");
        }
        if (request.mode() == ModeCommande.LIVRAISON
                && (request.adresseLivraison() == null || request.adresseLivraison().isBlank())) {
            throw badRequest("L'adresse de livraison est obligatoire pour une commande en livraison.");
        }
        if (request.lignesCommande() == null || request.lignesCommande().isEmpty()) {
            throw badRequest("Une commande doit contenir au moins une ligne.");
        }
        if (request.lignesCommande().stream().anyMatch(line ->
                line == null || line.quantite() <= 0 || line.platId() == null || line.platId().isBlank())) {
            throw badRequest("Chaque ligne doit contenir un plat valide et une quantité positive.");
        }

        var restaurant = restaurantClient.findById(request.restaurantId());
        if (restaurant == null || !request.restaurantId().equals(restaurant.id())) {
            throw new CommandeConflictException("Le restaurant demandé est invalide.");
        }
        if (!restaurant.disponible()) {
            throw new CommandeConflictException("Le restaurant est fermé et n'accepte pas les commandes.");
        }
        MenuListResponse menusResponse = menuClient.findMenusByRestaurantId(request.restaurantId());
        if (menusResponse == null || menusResponse.menus() == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_GATEWAY,
                    "Réponse invalide de Menu-Service.");
        }

        List<LigneCommande> lines = request.lignesCommande().stream()
                .map(line -> validerEtCalculerLigne(line, request.restaurantId(), menusResponse))
                .toList();
        BigDecimal subtotal = lines.stream()
                .map(LigneCommande::getSousTotal)
                .reduce(ZERO, BigDecimal::add);
        BigDecimal total = subtotal.add(fraisLivraison(request.mode())).setScale(2, RoundingMode.HALF_UP);
        return new ValuedLines(lines, total);
    }

    private LigneCommande validerEtCalculerLigne(
            LigneCommandeRequest request, Integer restaurantId, MenuListResponse menusResponse) {
        PlatResponse plat = menuClient.findPlatById(request.platId());
        if (plat == null || !request.platId().equals(plat.id()) || plat.menuId() == null) {
            throw new CommandeConflictException("Le plat demandé est invalide : " + request.platId());
        }
        if (!plat.disponible()) {
            throw new CommandeConflictException("Le plat n'est pas disponible : " + request.platId());
        }
        if (!Double.isFinite(plat.prix()) || plat.prix() <= 0) {
            throw new CommandeConflictException("Le prix du plat distant est invalide : " + request.platId());
        }

        MenuResponse.Menu menu = menusResponse.menus().stream()
                .filter(candidate -> candidate != null && Objects.equals(candidate.id(), plat.menuId()))
                .findFirst()
                .orElse(null);
        if (menu == null) {
            throw new CommandeConflictException("Le menu du plat est introuvable : " + request.platId());
        }
        if (!restaurantId.equals(menu.restaurantId())) {
            throw new CommandeConflictException("Tous les plats doivent appartenir au restaurant de la commande.");
        }
        if (!"ACTIF".equals(menu.statut())) {
            throw new CommandeConflictException("Le menu du plat n'est pas actif : " + request.platId());
        }

        BigDecimal price = BigDecimal.valueOf(plat.prix()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal lineTotal = price.multiply(BigDecimal.valueOf(request.quantite()))
                .setScale(2, RoundingMode.HALF_UP);
        return new LigneCommande(request.platId(), request.quantite(), price, lineTotal);
    }

    private String adresse(CommandeRequest request) {
        if (request.mode() != ModeCommande.LIVRAISON) {
            return null;
        }
        return request.adresseLivraison().trim();
    }

    private BigDecimal fraisLivraison(ModeCommande mode) {
        return mode == ModeCommande.LIVRAISON ? DELIVERY_FEE : ZERO;
    }

    private org.springframework.web.server.ResponseStatusException badRequest(String detail) {
        return new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.BAD_REQUEST, detail);
    }

    private Commande trouverAccessible(Long id, String actorId, boolean admin) {
        Commande commande = commandeRepository.findById(id).orElseThrow(() -> new CommandeNotFoundException(id));
        if (!admin && !Objects.equals(commande.getClientId(), actorId)) {
            throw new CommandeNotFoundException(id);
        }
        return commande;
    }

    private void verifierClient(String clientId, String actorId, boolean admin) {
        if (!admin && !Objects.equals(clientId, actorId)) {
            throw new AccessDeniedException("Le client ne peut accéder qu'à ses propres commandes.");
        }
    }

    private void verifierDroitsStatut(
            Commande commande,
            StatutCommande nouveauStatut,
            String actorId,
            String actorEmail,
            Set<String> authorities,
            boolean admin) {
        if (admin) {
            return;
        }
        if (authorities.contains("ROLE_CLIENT")) {
            if (!Objects.equals(commande.getClientId(), actorId)) {
                throw new CommandeNotFoundException(commande.getId());
            }
            if (nouveauStatut != StatutCommande.ANNULEE) {
                throw new AccessDeniedException("Un client peut uniquement annuler sa commande.");
            }
            return;
        }
        if (authorities.contains("ROLE_RESTAURATEUR")) {
            verifierProprietaireRestaurant(commande.getRestaurantId(), actorEmail);
            if (!Set.of(StatutCommande.ACCEPTEE,
                    StatutCommande.EN_PREPARATION, StatutCommande.PRETE).contains(nouveauStatut)) {
                throw new AccessDeniedException("Ce rôle ne peut pas définir ce statut de commande.");
            }
            return;
        }
        if (authorities.contains("ROLE_LIVREUR")) {
            if (!Set.of(StatutCommande.EN_LIVRAISON, StatutCommande.LIVREE).contains(nouveauStatut)) {
                throw new AccessDeniedException("Ce rôle ne peut pas définir ce statut de commande.");
            }
            return;
        }
        throw new AccessDeniedException("Rôle non autorisé à modifier le statut de la commande.");
    }

    private void verifierProprietaireRestaurant(Integer restaurantId, String email) {
        boolean ownsRestaurant = restaurantsDuRestaurateur(email).stream()
                .anyMatch(restaurant -> restaurantId.equals(restaurant.id()));
        if (!ownsRestaurant) {
            throw new AccessDeniedException("Vous ne pouvez gérer que les commandes de vos restaurants.");
        }
    }

    private List<RestaurantResponse> restaurantsDuRestaurateur(String email) {
        if (email == null || email.isBlank()) {
            throw new AccessDeniedException("L’adresse e-mail du restaurateur est absente.");
        }
        List<RestaurantResponse> restaurants = restaurantClient.findMyRestaurants();
        if (restaurants == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_GATEWAY,
                    "Réponse invalide de Restaurant-Service.");
        }
        return restaurants;
    }

    private CommandeResponse toResponse(Commande commande) {
        List<LigneCommandeResponse> lines = commande.getLignesCommande().stream()
                .map(line -> new LigneCommandeResponse(
                        line.getId(),
                        line.getPlatId(),
                        line.getQuantite(),
                        line.getPrix(),
                        line.getSousTotal()))
                .toList();
        return new CommandeResponse(
                commande.getId(),
                commande.getClientId(),
                commande.getRestaurantId(),
                commande.getMode(),
                commande.getAdresseLivraison(),
                commande.getFraisLivraison(),
                lines,
                commande.getMontantTotal(),
                commande.getDateCommande(),
                commande.getStatut());
    }

    private record ValuedLines(List<LigneCommande> lines, BigDecimal total) {
    }
}
