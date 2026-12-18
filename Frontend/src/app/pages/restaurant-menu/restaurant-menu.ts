import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { TiltDirective } from '../../directives/tilt.directive';
import { CartItem, Dish, Restaurant } from '../../models/yalla.models';
import { CartService } from '../../services/cart.service';
import { DataService } from '../../services/data.service';

@Component({
  selector: 'app-restaurant-menu',
  imports: [RouterLink, TiltDirective],
  templateUrl: './restaurant-menu.html',
})
export class RestaurantMenuComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly data = inject(DataService);
  private readonly cartService = inject(CartService);

  readonly restaurant = signal<Restaurant>(this.data.restaurants[0]);
  readonly activeCategory = signal<string>('Tout');
  readonly quantities = signal<Record<number, number>>({});
  readonly bumpActive = signal(false);
  readonly shakeActive = signal(false);

  readonly categories = computed(() => {
    const r = this.restaurant();
    const unique = Array.from(new Set(r.dishes.map((d) => d.category)));
    return ['Tout', ...unique];
  });

  readonly visibleDishes = computed(() => {
    const cat = this.activeCategory();
    const r = this.restaurant();
    return r.dishes
      .map((dish, index) => ({ dish, index }))
      .filter(({ dish }) => cat === 'Tout' || dish.category === cat);
  });

  readonly cartEntries = computed(() => {
    const r = this.restaurant();
    const qMap = this.quantities();
    return Object.keys(qMap)
      .map((k) => Number(k))
      .filter((i) => qMap[i] > 0 && r.dishes[i])
      .map((i) => {
        const dish: Dish = r.dishes[i];
        const qty = qMap[i];
        return { name: dish.name, qty, lineTotal: dish.price * qty };
      });
  });

  readonly totalCount = computed(() =>
    this.cartEntries().reduce((sum, entry) => sum + entry.qty, 0)
  );

  readonly totalAmount = computed(() =>
    this.cartEntries().reduce((sum, entry) => sum + entry.lineTotal, 0)
  );

  ngOnInit(): void {
    this.route.queryParamMap.subscribe((params) => {
      const idParam = this.route.snapshot.paramMap.get('id') ?? params.get('id');
      const idx = idParam ? Number(idParam) : 0;
      const r = this.data.getRestaurantById(Number.isFinite(idx) ? idx : 0);
      this.restaurant.set(r);
      this.activeCategory.set('Tout');

      const nextQ: Record<number, number> = {};
      const existing = this.cartService.cart();
      if (existing && existing.r === r.name) {
        for (const item of existing.items) {
          const i = r.dishes.findIndex((d) => d.name === item.n);
          if (i >= 0) nextQ[i] = item.q;
        }
      }
      this.quantities.set(nextQ);
    });
  }

  selectCategory(cat: string): void {
    this.activeCategory.set(cat);
  }

  addDish(index: number): void {
    this.quantities.update((prev) => ({
      ...prev,
      [index]: (prev[index] ?? 0) + 1,
    }));
    this.syncCart();
    this.triggerBump();
  }

  clearCart(): void {
    this.quantities.set({});
    this.syncCart();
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
    const r = this.restaurant();
    const qMap = this.quantities();
    const items: CartItem[] = Object.keys(qMap)
      .map((k) => Number(k))
      .filter((i) => qMap[i] > 0 && r.dishes[i])
      .map((i) => ({
        n: r.dishes[i].name,
        p: r.dishes[i].price,
        q: qMap[i],
      }));
    this.cartService.setRestaurantCart(r.name, items);
  }

  private triggerBump(): void {
    this.bumpActive.set(false);
    setTimeout(() => this.bumpActive.set(true), 0);
    setTimeout(() => this.bumpActive.set(false), 450);
  }
}
