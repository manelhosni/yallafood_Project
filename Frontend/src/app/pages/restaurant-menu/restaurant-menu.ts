import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { EMPTY, catchError, map, of, switchMap } from 'rxjs';
import {
  CartItem,
  CompleteMenuRecord,
  MenuCategoryWithDishes,
  MenuDishRecord,
  RestaurantRecord,
} from '../../models/yalla.models';
import { CartService } from '../../services/cart.service';
import { MenuApiService } from '../../services/menu-api.service';
import { RestaurantApiService } from '../../services/restaurant-api.service';

interface MenuPageData {
  restaurant: RestaurantRecord | null;
  menus: CompleteMenuRecord[];
}

interface VisibleCategory extends MenuCategoryWithDishes {
  plats: MenuDishRecord[];
}

@Component({
  selector: 'app-restaurant-menu',
  imports: [RouterLink],
  templateUrl: './restaurant-menu.html',
})
export class RestaurantMenuComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly restaurantApi = inject(RestaurantApiService);
  private readonly menuApi = inject(MenuApiService);
  private readonly cartService = inject(CartService);
  private readonly destroyRef = inject(DestroyRef);

  readonly restaurant = signal<RestaurantRecord | null>(null);
  readonly menus = signal<CompleteMenuRecord[]>([]);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly activeCategory = signal('Tout');
  readonly quantities = signal<Record<string, number>>({});
  readonly bumpActive = signal(false);
  readonly shakeActive = signal(false);

  readonly categories = computed(() => [
    'Tout',
    ...new Set(
      this.menus().flatMap((menu) => menu.categories.map((category) => category.categorie.nom))
    ),
  ]);

  readonly totalCount = computed(() =>
    Object.values(this.quantities()).reduce((sum, quantity) => sum + quantity, 0)
  );

  readonly cartEntries = computed(() => {
    const quantities = this.quantities();
    const dishesById = new Map<string, MenuDishRecord>();
    this.menus()
      .flatMap((menu) => menu.categories.flatMap((category) => category.plats))
      .forEach((dish) => dishesById.set(dish.id, dish));

    return [...dishesById.values()]
      .filter((dish) => (quantities[dish.id] ?? 0) > 0 && dish.disponible)
      .map((dish) => {
        const qty = quantities[dish.id];
        return { id: dish.id, name: dish.nom, price: dish.prix, qty, lineTotal: dish.prix * qty };
      });
  });

  readonly totalAmount = computed(() =>
    this.cartEntries().reduce((sum, entry) => sum + entry.lineTotal, 0)
  );

  ngOnInit(): void {
    this.route.paramMap
      .pipe(
        map((params) => Number(params.get('id'))),
        switchMap((restaurantId) => {
          this.loading.set(true);
          this.error.set('');
          this.restaurant.set(null);
          this.menus.set([]);
          this.activeCategory.set('Tout');
          this.quantities.set({});

          if (!Number.isInteger(restaurantId) || restaurantId <= 0) {
            this.error.set('Restaurant introuvable.');
            this.loading.set(false);
            return EMPTY;
          }

          return this.restaurantApi.getRestaurants().pipe(
            switchMap((restaurants) => {
              const restaurant = restaurants.find((item) => item.id === restaurantId);
              if (!restaurant) {
                return of<MenuPageData>({ restaurant: null, menus: [] });
              }
              return this.menuApi
                .getActiveMenusForRestaurant(restaurantId)
                .pipe(map((menus) => ({ restaurant, menus })));
            }),
            catchError((error: unknown) => {
              this.error.set(this.errorMessage(error));
              this.loading.set(false);
              return EMPTY;
            })
          );
        }),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe((data) => {
        this.restaurant.set(data.restaurant);
        this.menus.set(data.menus);
        this.loading.set(false);

        if (!data.restaurant) {
          this.error.set('Ce restaurant n’existe pas ou n’est pas disponible.');
          return;
        }

        const existing = this.cartService.cart();
        const nextQuantities: Record<string, number> = {};
        if (existing?.r === data.restaurant.nom) {
          const availableDishes = data.menus.flatMap((menu) =>
            menu.categories.flatMap((category) => category.plats.filter((dish) => dish.disponible))
          );
          const identifiedItems = existing.items.map((item) => {
            const matches = availableDishes.filter((dish) =>
              item.platId ? dish.id === item.platId : dish.nom === item.n
            );
            const dish = matches.length === 1 ? matches[0] : undefined;
            if (!dish) return null;

            nextQuantities[dish.id] = item.q;
            return { n: dish.nom, p: dish.prix, q: item.q, platId: dish.id };
          });
          const cartItems: CartItem[] = [];
          for (const item of identifiedItems) {
            if (item) cartItems.push(item);
          }
          if (cartItems.length === existing.items.length) {
            this.cartService.setRestaurantCart(
              data.restaurant.nom,
              cartItems,
              data.restaurant.id
            );
          }
        }
        this.quantities.set(nextQuantities);
      });
  }

  visibleCategories(categories: MenuCategoryWithDishes[]): VisibleCategory[] {
    return categories
      .filter(
        ({ categorie }) =>
          this.activeCategory() === 'Tout' || categorie.nom === this.activeCategory()
      )
      .map((category) => ({
        ...category,
        plats: category.plats.filter((dish) => dish.disponible),
      }))
      .filter((category) => category.plats.length > 0);
  }

  imageForDish(dish: MenuDishRecord): string {
    return this.menuApi.dishImageUrl(dish.imageUrl);
  }

  imageForMenu(menu: CompleteMenuRecord): string {
    return this.menuApi.menuImageUrl(menu.menu.imageUrl ?? '');
  }

  onMenuImageError(event: Event): void {
    const image = event.currentTarget;
    if (image instanceof HTMLImageElement) image.hidden = true;
  }

  onDishImageError(event: Event): void {
    const image = event.currentTarget;
    if (!(image instanceof HTMLImageElement)) return;

    if (image.dataset['fallbackApplied'] === 'true') {
      image.hidden = true;
      return;
    }

    image.dataset['fallbackApplied'] = 'true';
    image.src = 'img/menu/1.jpg';
  }

  selectCategory(category: string): void {
    this.activeCategory.set(category);
  }

  addDish(dish: MenuDishRecord): void {
    this.quantities.update((previous) => ({
      ...previous,
      [dish.id]: (previous[dish.id] ?? 0) + 1,
    }));
    this.syncCart();
    this.triggerBump();
  }

  clearCart(): void {
    this.quantities.set({});
    this.cartService.clear();
  }

  goToCheckout(event: Event): void {
    if (this.totalCount() === 0) {
      event.preventDefault();
      this.shakeActive.set(false);
      setTimeout(() => this.shakeActive.set(true), 0);
      setTimeout(() => this.shakeActive.set(false), 550);
      return;
    }
    this.router.navigate(['/checkout']);
  }

  private syncCart(): void {
    const restaurant = this.restaurant();
    if (!restaurant) return;

    const items: CartItem[] = this.cartEntries().map((entry) => ({
      n: entry.name,
      p: entry.price,
      q: entry.qty,
      platId: entry.id,
    }));
    this.cartService.setRestaurantCart(restaurant.nom, items, restaurant.id);
  }

  private errorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      return `Impossible de charger le restaurant et ses menus (HTTP ${error.status}).`;
    }
    return 'Impossible de charger le restaurant et ses menus.';
  }

  private triggerBump(): void {
    this.bumpActive.set(false);
    setTimeout(() => this.bumpActive.set(true), 0);
    setTimeout(() => this.bumpActive.set(false), 450);
  }
}
