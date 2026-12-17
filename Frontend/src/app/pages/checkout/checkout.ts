import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { CartService } from '../../services/cart.service';
import { EffectsService } from '../../services/effects.service';
import { OrderService } from '../../services/order.service';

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

  readonly paymentMethods = [
    { label: 'Espèces', icon: 'fas fa-money-bill-wave fa-lg text-danger' },
    { label: 'Carte livraison', icon: 'fas fa-credit-card fa-lg text-danger' },
    { label: 'En ligne', icon: 'fas fa-mobile-screen fa-lg text-danger' },
  ];

  name = '';
  phone = '';
  address = '';
  city = '';
  floor = '';
  notes = '';

  readonly paymentMethod = signal('Espèces');
  readonly submittedOrderId = signal<string | null>(null);

  private navTimer?: ReturnType<typeof setTimeout>;

  ngOnInit(): void {
    const u = this.auth.user();
    if (u) {
      this.name = u.name;
      this.phone = u.phone || '';
      this.address = u.address || '';
    }
  }

  ngOnDestroy(): void {
    if (this.navTimer) clearTimeout(this.navTimer);
  }

  selectPayment(method: string): void {
    this.paymentMethod.set(method);
  }

  changeQty(index: number, delta: number): void {
    this.cart.updateQuantity(index, delta);
  }

  onSubmit(): void {
    const activeCart = this.cart.cart();
    if (!activeCart || !activeCart.items.length || this.submittedOrderId()) return;

    const id = 'YF-' + (2100 + Math.floor(Math.random() * 900));
    this.orderService.saveOrder({
      id,
      r: activeCart.r,
      items: activeCart.items.map((i) => ({ ...i })),
      name: this.name,
      tel: this.phone,
      addr: `${this.address}, ${this.city}`,
      pay: this.paymentMethod(),
    });
    this.submittedOrderId.set(id);
    this.effects.launchConfetti();

    this.navTimer = setTimeout(() => {
      this.cart.clear();
      this.router.navigate(['/tracking']);
    }, 1800);
  }
}
