import { Injectable, signal } from '@angular/core';
import { OrderRecord } from '../models/yalla.models';

const STORAGE_KEY = 'yfOrder';

@Injectable({ providedIn: 'root' })
export class OrderService {
  private readonly state = signal<OrderRecord | null>(this.readFromStorage());

  readonly lastOrder = this.state.asReadonly();

  saveOrder(order: OrderRecord): void {
    this.state.set(order);
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(order));
    } catch {
      // Ignore storage errors
    }
  }

  private readFromStorage(): OrderRecord | null {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      return raw ? (JSON.parse(raw) as OrderRecord) : null;
    } catch {
      return null;
    }
  }
}
