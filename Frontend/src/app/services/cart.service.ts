import { Injectable, computed, signal } from '@angular/core';
import { Cart, CartItem } from '../models/yalla.models';

const STORAGE_KEY = 'yfCart';

@Injectable({ providedIn: 'root' })
export class CartService {
  private readonly state = signal<Cart | null>(this.readFromStorage());

  readonly cart = this.state.asReadonly();
  readonly itemCount = computed(() => {
    const c = this.state();
    if (!c) return 0;
    return c.items.reduce((sum, item) => sum + item.q, 0);
  });
  readonly subtotal = computed(() => {
    const c = this.state();
    if (!c) return 0;
    return c.items.reduce((sum, item) => sum + item.p * item.q, 0);
  });

  setRestaurantCart(restaurantName: string, items: CartItem[], restaurantId?: number): void {
    const next: Cart = { r: restaurantName, restaurantId, items };
    this.state.set(next);
    this.persist(next);
  }

  addItem(restaurantName: string, name: string, price: number, qty = 1): void {
    const current = this.state();
    const base: Cart =
      current && current.r === restaurantName
        ? { r: current.r, items: current.items.map((i) => ({ ...i })) }
        : { r: restaurantName, items: [] };
    const existing = base.items.find((i) => i.n === name);
    if (existing) {
      existing.q += qty;
    } else {
      base.items.push({ n: name, p: price, q: qty });
    }
    this.state.set(base);
    this.persist(base);
  }

  updateQuantity(index: number, delta: number): void {
    const current = this.state();
    if (!current) return;
    const items = current.items.map((i) => ({ ...i }));
    const target = items[index];
    if (!target) return;
    target.q += delta;
    if (target.q < 1) {
      items.splice(index, 1);
    }
    const next: Cart = { r: current.r, items };
    this.state.set(next.items.length ? next : null);
    this.persist(next);
  }

  clear(): void {
    this.state.set(null);
    try {
      localStorage.removeItem(STORAGE_KEY);
    } catch {
      // Ignore storage errors (private mode / quota)
    }
  }

  private readFromStorage(): Cart | null {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return null;
      const parsed = JSON.parse(raw) as Cart;
      if (!parsed || !Array.isArray(parsed.items)) return null;
      return parsed;
    } catch {
      return null;
    }
  }

  private persist(cart: Cart): void {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(cart));
    } catch {
      // Ignore storage errors
    }
  }
}
