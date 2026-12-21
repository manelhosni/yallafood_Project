package com.yallafood.commandeservice.service;

import com.yallafood.commandeservice.client.MenuClient;
import com.yallafood.commandeservice.client.RestaurantClient;
import com.yallafood.commandeservice.dto.CommandeRequest;
import com.yallafood.commandeservice.dto.LigneCommandeRequest;
import com.yallafood.commandeservice.dto.MenuListResponse;
import com.yallafood.commandeservice.dto.MenuResponse;
import com.yallafood.commandeservice.dto.PlatResponse;
import com.yallafood.commandeservice.dto.RestaurantResponse;
import com.yallafood.commandeservice.entity.ModeCommande;
import com.yallafood.commandeservice.entity.StatutCommande;
import com.yallafood.commandeservice.exception.CommandeConflictException;
import com.yallafood.commandeservice.messaging.CommandeLifecycleEvent;
import com.yallafood.commandeservice.messaging.CommandeValidatedEvent;
import com.yallafood.commandeservice.repository.CommandeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class CommandeManagementServiceTests {

    @Mock
    private CommandeRepository commandeRepository;

    @Mock
    private RestaurantClient restaurantClient;

    @Mock
    private MenuClient menuClient;

    @Mock
    private ApplicationEventPublisher applicationEventPublisher;

    private CommandeManagementService service;

    @BeforeEach
    void setUp() {
        service = new CommandeManagementService(
                commandeRepository, restaurantClient, menuClient, applicationEventPublisher);
    }

    @Test
    void createsCommandeAndCalculatesTotalFromCatalogPrice() {
        prepareValidReferences();
        when(commandeRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.creer(
                request(List.of(new LigneCommandeRequest("plat-7", 2))), "client-1", false, null);

        assertEquals(new BigDecimal("23.20"), result.montantTotal());
        assertEquals(new BigDecimal("3.00"), result.fraisLivraison());
        assertEquals(new BigDecimal("10.10"), result.lignesCommande().get(0).prix());
        assertEquals(new BigDecimal("20.20"), result.lignesCommande().get(0).sousTotal());
        assertEquals(StatutCommande.EN_ATTENTE, result.statut());
        verify(menuClient).findPlatById("plat-7");
        verify(menuClient).findMenusByRestaurantId(3);
    }

    @Test
    void rejectsCommandeWithoutLines() {
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> service.creer(request(List.of()), "client-1", false, null))
                .getStatusCode().value());
        verify(restaurantClient, never()).findById(any());
    }

    @Test
    void rejectsUnavailableDishAndDoesNotSave() {
        when(restaurantClient.findById(3))
                .thenReturn(new RestaurantResponse(3, "Yalla", "Tunis", null, 2, true));
        when(menuClient.findMenusByRestaurantId(3)).thenReturn(menus(menu("menu-3", 3, "ACTIF")));
        when(menuClient.findPlatById("plat-7")).thenReturn(plat("plat-7", false));

        assertThrows(CommandeConflictException.class,
                () -> service.creer(
                        request(List.of(new LigneCommandeRequest("plat-7", 1))), "client-1", false, null));
        verify(commandeRepository, never()).save(any());
    }

    @Test
    void rejectsOrderWhenRestaurantIsClosedBeforeReadingMenu() {
        when(restaurantClient.findById(3))
                .thenReturn(new RestaurantResponse(3, "Yalla", "Tunis", null, 2, false));

        assertThrows(CommandeConflictException.class,
                () -> service.creer(
                        request(List.of(new LigneCommandeRequest("plat-7", 1))), "client-1", false, null));
        verify(menuClient, never()).findMenusByRestaurantId(3);
        verify(commandeRepository, never()).save(any());
    }

    @Test
    void rejectsMissingDishReference() {
        when(restaurantClient.findById(3))
                .thenReturn(new RestaurantResponse(3, "Yalla", "Tunis", null, 2, true));
        when(menuClient.findMenusByRestaurantId(3)).thenReturn(menus(menu("menu-3", 3, "ACTIF")));
        when(menuClient.findPlatById("missing")).thenReturn(null);

        assertThrows(CommandeConflictException.class,
                () -> service.creer(
                        request(List.of(new LigneCommandeRequest("missing", 1))), "client-1", false, null));
        verify(commandeRepository, never()).save(any());
    }

    @Test
    void rejectsDishFromAnotherRestaurant() {
        when(restaurantClient.findById(3))
                .thenReturn(new RestaurantResponse(3, "Yalla", "Tunis", null, 2, true));
        when(menuClient.findMenusByRestaurantId(3)).thenReturn(menus(menu("menu-3", 9, "ACTIF")));
        when(menuClient.findPlatById("plat-7")).thenReturn(plat("plat-7", true));

        assertThrows(CommandeConflictException.class,
                () -> service.creer(
                        request(List.of(new LigneCommandeRequest("plat-7", 1))), "client-1", false, null));
        verify(commandeRepository, never()).save(any());
    }

    @Test
    void rejectsClientIdThatDoesNotMatchAuthenticatedSubject() {
        assertThrows(AccessDeniedException.class,
                () -> service.creer(
                        request(List.of(new LigneCommandeRequest("plat-7", 1))), "another-client", false, null));
        verify(restaurantClient, never()).findById(any());
    }

    @Test
    void emitsExistingValidatedRoutingKeyAfterConfirmation() {
        var commande = commande();
        ReflectionTestUtils.setField(commande, "id", 42L);
        when(commandeRepository.findById(42L)).thenReturn(Optional.of(commande));
        when(commandeRepository.save(commande)).thenReturn(commande);

        service.modifierStatut(42L, StatutCommande.ACCEPTEE, "client-1", null, Set.of("ROLE_ADMIN"));

        ArgumentCaptor<CommandeValidatedEvent> event = ArgumentCaptor.forClass(CommandeValidatedEvent.class);
        verify(applicationEventPublisher).publishEvent(event.capture());
        assertEquals(42L, event.getValue().commandeId());
        assertEquals("client-1", event.getValue().clientId());
        assertEquals(3, event.getValue().restaurantId());
        assertEquals(List.of("plat-7"), event.getValue().platIds());
    }

    @Test
    void rejectsIllegalStatusTransition() {
        var commande = commande();
        commande.setStatut(StatutCommande.LIVREE);
        when(commandeRepository.findById(42L)).thenReturn(Optional.of(commande));

        assertThrows(CommandeConflictException.class,
                () -> service.modifierStatut(
                        42L, StatutCommande.EN_PREPARATION, "client-1", null, Set.of("ROLE_ADMIN")));
        verify(commandeRepository, never()).save(any());
    }

    @Test
    void onlyTheRestaurantOwnerCanAcceptItsCommande() {
        var commande = commande();
        when(commandeRepository.findById(42L)).thenReturn(Optional.of(commande));
        when(commandeRepository.save(commande)).thenReturn(commande);
        when(restaurantClient.findMyRestaurants())
                .thenReturn(List.of(new RestaurantResponse(3, "Yalla", "Tunis", null, 2, true)));

        service.modifierStatut(
                42L, StatutCommande.ACCEPTEE, "owner-1", "owner@example.test", Set.of("ROLE_RESTAURATEUR"));

        verify(applicationEventPublisher).publishEvent(any(CommandeValidatedEvent.class));
    }

    @Test
    void rejectsStatusChangeWhenRestaurantIsNotOwnedByActor() {
        var commande = commande();
        when(commandeRepository.findById(42L)).thenReturn(Optional.of(commande));
        when(restaurantClient.findMyRestaurants()).thenReturn(List.of());

        assertThrows(AccessDeniedException.class,
                () -> service.modifierStatut(
                        42L, StatutCommande.ACCEPTEE, "owner-2", "other@example.test",
                        Set.of("ROLE_RESTAURATEUR")));
        verify(commandeRepository, never()).save(any());
    }

    private void prepareValidReferences() {
        when(restaurantClient.findById(3))
                .thenReturn(new RestaurantResponse(3, "Yalla", "Tunis", null, 2, true));
        when(menuClient.findMenusByRestaurantId(3)).thenReturn(menus(menu("menu-3", 3, "ACTIF")));
        when(menuClient.findPlatById("plat-7")).thenReturn(plat("plat-7", true));
    }

    private CommandeRequest request(List<LigneCommandeRequest> lines) {
        return new CommandeRequest(
                "client-1",
                3,
                ModeCommande.LIVRAISON,
                "10 rue de Tunis",
                new BigDecimal("3.50"),
                lines);
    }

    private PlatResponse plat(String id, boolean disponible) {
        return new PlatResponse(id, "menu-3", null, List.of(), "Plat", null, 10.10, null, 0, disponible, 5, null);
    }

    private MenuResponse menu(String id, Integer restaurantId, String status) {
        return new MenuResponse(
                "8085",
                new MenuResponse.Menu(id, restaurantId, "Menu", null, status, null, null, null),
                null);
    }

    private MenuListResponse menus(MenuResponse menu) {
        return new MenuListResponse("8085", List.of(menu.menu()));
    }

    private com.yallafood.commandeservice.entity.Commande commande() {
        var commande = new com.yallafood.commandeservice.entity.Commande(
                "client-1",
                3,
                ModeCommande.LIVRAISON,
                "10 rue de Tunis",
                new BigDecimal("3.50"),
                new BigDecimal("13.60"),
                java.time.Instant.now(),
                StatutCommande.EN_ATTENTE);
        commande.ajouterLigne(new com.yallafood.commandeservice.entity.LigneCommande(
                "plat-7", 1, new BigDecimal("10.10"), new BigDecimal("10.10")));
        return commande;
    }
}
