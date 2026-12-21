import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Observable, map, of, switchMap, throwError } from 'rxjs';
import {
  CommandeRequest,
  CommandeResponse,
  CompleteMenuRecord,
  RestaurantRecord,
} from '../../models/yalla.models';
import { AuthService } from '../../services/auth.service';
import { CartService } from '../../services/cart.service';
import { EffectsService } from '../../services/effects.service';
import { httpErrorMessage } from '../../services/http-error-message';
import { MenuApiService } from '../../services/menu-api.service';
import { OrderService } from '../../services/order.service';
import { RestaurantApiService } from '../../services/restaurant-api.service';

interface CheckoutCatalog {
  restaurant: RestaurantRecord | null;
  menus: CompleteMenuRecord[];
}

@Component({
  selector: 'app-checkout',
  imports: [FormsModule, RouterLink],
  templateUrl: './checkout.html',
})
export class CheckoutComponent implements OnInit, OnDestroy {
  readonly cart = inject(CartService);
  private readonly auth = inject(AuthService);
  private readonly orderService = inject(OrderService);
  private readonly effects = inject(EffectsService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly restaurantApi = inject(RestaurantApiService);
  private readonly menuApi = inject(MenuApiService);
  private readonly idempotencyStorageKey = 'yfPendingCommandeRequest';
  private fallbackIdempotency: { fingerprint: string; key: string } | null = null;

  readonly paymentMethods = [
    { label: 'Espèces', icon: 'fas fa-money-bill-wave fa-lg text-danger' },
    { label: 'Carte livraison', icon: 'fas fa-credit-card fa-lg text-danger' },
    { label: 'En ligne', icon: 'fas fa-mobile-screen fa-lg text-danger' },
  ];

  readonly deliveryFee = 3;
  readonly isSubmitting = signal(false);
  readonly catalogLoading = signal(false);
  readonly cartCatalogValid = signal(false);
  readonly restaurantOpen = signal<boolean | null>(null);
  readonly errorMessage = signal('');
  readonly createdOrder = signal<CommandeResponse | null>(null);
  readonly submittedOrderId = computed(() => this.createdOrder()?.id ?? null);
  readonly cartIsOrderable = computed(() => {
    const activeCart = this.cart.cart();
    return !!activeCart
      && typeof activeCart.restaurantId === 'number'
      && activeCart.restaurantId > 0
      && activeCart.items.length > 0
      && activeCart.items.every((item) => !!item.platId?.trim());
  });
  readonly canSubmit = computed(() =>
    this.cartIsOrderable()
    && this.cartCatalogValid()
    && this.restaurantOpen() === true
    && !this.catalogLoading()
    && !this.isSubmitting()
  );

  name = '';
  phone = '';
  address = '';
  city = '';
  floor = '';
  notes = '';

  readonly paymentMethod = signal('Espèces');

  private navTimer?: ReturnType<typeof setTimeout>;

  ngOnInit(): void {
    const user = this.auth.user();
    if (user) {
      this.name = user.name;
      this.phone = user.phone || '';
      this.address = user.address || '';
    }
    this.refreshCartCatalog();
  }

  ngOnDestroy(): void {
    if (this.navTimer) clearTimeout(this.navTimer);
  }

  selectPayment(method: string): void {
    this.paymentMethod.set(method);
  }

  changeQty(index: number, delta: number): void {
    if (!this.isSubmitting() && !this.submittedOrderId()) {
      this.cart.updateQuantity(index, delta);
    }
  }

  onSubmit(): void {
    if (this.isSubmitting() || this.submittedOrderId()) return;

    const activeCart = this.cart.cart();
    const subject = this.auth.user()?.subject;
    if (!subject) {
      this.errorMessage.set('Votre session est indisponible. Reconnectez-vous puis réessayez.');
      return;
    }
    if (!activeCart?.items.length) {
      this.errorMessage.set('Votre panier est vide.');
      return;
    }
    if (!this.cartIsOrderable()) {
      this.errorMessage.set(
        'Pour commander, ajoutez des plats identifiés depuis le menu d’un restaurant.'
      );
      return;
    }
    const restaurantId = activeCart.restaurantId;
    if (typeof restaurantId !== 'number') {
      this.errorMessage.set('Le restaurant du panier est invalide. Rechargez son menu.');
      return;
    }

    this.errorMessage.set('');
    this.isSubmitting.set(true);
    this.loadCatalog()
      .pipe(
        map((catalog) => {
          const validationError = this.validateAndRefreshCart(catalog);
          if (validationError) throw new Error(validationError);
          return this.buildRequest(subject, restaurantId);
        }),
        switchMap((request) => {
          const idempotencyKey = this.idempotencyKeyFor(request);
          return this.orderService.create(request, idempotencyKey)
            .pipe(map((order) => ({ order, idempotencyKey })));
        }),
      )
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: ({ order }) => {
          this.createdOrder.set(order);
          this.isSubmitting.set(false);
          this.clearIdempotencyKey();
          this.cart.clear();
          this.effects.launchConfetti();
          this.navTimer = setTimeout(
            () => void this.router.navigate(['/tracking', order.id]),
            1800
          );
        },
        error: (error: unknown) => {
          this.errorMessage.set(
            error instanceof Error && !(error instanceof HttpErrorResponse)
              ? error.message
              : httpErrorMessage(error, 'Impossible de créer la commande. Vérifiez les informations saisies.')
          );
          this.isSubmitting.set(false);
        },
      });
  }

  private refreshCartCatalog(): void {
    if (!this.cart.cart()?.items.length) return;
    this.catalogLoading.set(true);
    this.loadCatalog()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (catalog) => {
          this.errorMessage.set(this.validateAndRefreshCart(catalog) ?? '');
          this.catalogLoading.set(false);
        },
        error: (error: unknown) => {
          this.restaurantOpen.set(false);
          this.cartCatalogValid.set(false);
          this.errorMessage.set(httpErrorMessage(error, 'Impossible de vérifier le restaurant et son menu.'));
          this.catalogLoading.set(false);
        },
      });
  }

  private loadCatalog(): Observable<CheckoutCatalog> {
    const restaurantId = this.cart.cart()?.restaurantId;
    if (typeof restaurantId !== 'number' || restaurantId <= 0) {
      return throwError(() => new Error('Le restaurant du panier est invalide. Rechargez son menu.'));
    }

    return this.restaurantApi.getRestaurants().pipe(
      map((restaurants) => restaurants.find((restaurant) => restaurant.id === restaurantId) ?? null),
      switchMap((restaurant) =>
        restaurant
          ? this.menuApi.getActiveMenusForRestaurant(restaurantId)
              .pipe(map((menus) => ({ restaurant, menus })))
          : of({ restaurant: null, menus: [] })
      )
    );
  }

  private validateAndRefreshCart(catalog: CheckoutCatalog): string | null {
    const currentCart = this.cart.cart();
    if (!catalog.restaurant || !currentCart) {
      this.restaurantOpen.set(false);
      this.cartCatalogValid.set(false);
      return 'Le restaurant du panier est introuvable. Choisissez un restaurant et son menu à nouveau.';
    }
    this.restaurantOpen.set(catalog.restaurant.disponible);
    if (!catalog.restaurant.disponible) {
      this.cartCatalogValid.set(false);
      return 'Ce restaurant est fermé et ne peut pas accepter votre commande pour le moment.';
    }

    const dishes = new Map(
      catalog.menus.flatMap((menu) =>
        menu.categories.flatMap((category) => category.plats.map((dish) => [dish.id, dish] as const))
      )
    );
    const freshItems = [];
    for (const item of currentCart.items) {
      const dish = item.platId ? dishes.get(item.platId) : undefined;
      if (!dish || !dish.disponible) {
        this.cartCatalogValid.set(false);
        return `Le plat « ${item.n} » n’est plus disponible. Modifiez votre panier avant de continuer.`;
      }
      if (!Number.isSafeInteger(item.q) || item.q <= 0) {
        this.cartCatalogValid.set(false);
        return `La quantité du plat « ${dish.nom} » est invalide.`;
      }
      freshItems.push({ n: dish.nom, p: dish.prix, q: item.q, platId: dish.id });
    }
    this.cart.setRestaurantCart(catalog.restaurant.nom, freshItems, catalog.restaurant.id);
    this.cartCatalogValid.set(true);
    return null;
  }

  private buildRequest(clientId: string, restaurantId: number): CommandeRequest {
    const activeCart = this.cart.cart();
    if (!activeCart?.items.length) throw new Error('Votre panier est vide.');

    const adresseLivraison = [
      this.address.trim(),
      this.floor.trim() ? `Étage / code porte : ${this.floor.trim()}` : '',
      this.city.trim(),
      this.notes.trim() ? `Instructions : ${this.notes.trim()}` : '',
    ].filter(Boolean).join(', ');
    if (adresseLivraison.length > 500) {
      throw new Error('L’adresse et les instructions ne doivent pas dépasser 500 caractères.');
    }

    return {
      clientId,
      restaurantId,
      mode: 'LIVRAISON',
      adresseLivraison,
      fraisLivraison: this.deliveryFee,
      lignesCommande: activeCart.items.map((item) => {
        if (!item.platId) throw new Error('Un article du panier ne correspond plus à un plat disponible.');
        return { platId: item.platId, quantite: item.q };
      }),
    };
  }

  private idempotencyKeyFor(request: CommandeRequest): string {
    const fingerprint = JSON.stringify(request);
    if (this.fallbackIdempotency?.fingerprint === fingerprint) {
      return this.fallbackIdempotency.key;
    }

    try {
      const saved = localStorage.getItem(this.idempotencyStorageKey);
      if (saved) {
        const parsed = JSON.parse(saved) as { fingerprint?: string; key?: string };
        if (parsed.fingerprint === fingerprint && parsed.key) {
          this.fallbackIdempotency = { fingerprint, key: parsed.key };
          return parsed.key;
        }
      }
    } catch {
      // Fall back to the in-memory key when browser storage is unavailable or invalid.
    }

    const key = crypto.randomUUID();
    this.fallbackIdempotency = { fingerprint, key };
    try {
      localStorage.setItem(this.idempotencyStorageKey, JSON.stringify({ fingerprint, key }));
    } catch {
      // The key remains stable for retries until this page is closed.
    }
    return key;
  }

  private clearIdempotencyKey(): void {
    this.fallbackIdempotency = null;
    try {
      localStorage.removeItem(this.idempotencyStorageKey);
    } catch {
      // The completed order cannot be resubmitted from this view.
    }
  }
}
