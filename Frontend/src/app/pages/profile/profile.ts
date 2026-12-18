import { Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { TiltDirective } from '../../directives/tilt.directive';
import { DeliveryTaskRow, RestoOrderRow, UserRole } from '../../models/yalla.models';
import { AuthService } from '../../services/auth.service';
import { DataService } from '../../services/data.service';
import { EffectsService } from '../../services/effects.service';
import { OrderService } from '../../services/order.service';

@Component({
  selector: 'app-profile',
  imports: [FormsModule, RouterLink, TiltDirective],
  templateUrl: './profile.html',
})
export class ProfileComponent implements OnInit, OnDestroy {
  readonly auth = inject(AuthService);
  readonly orderService = inject(OrderService);
  private readonly data = inject(DataService);
  private readonly effects = inject(EffectsService);
  private readonly router = inject(Router);

  private readonly roleLabels: Record<UserRole, string> = {
    CLIENT: 'Client',
    RESTAURATEUR: 'Restaurateur',
    LIVREUR: 'Livreur',
    ADMIN: 'Administrateur',
  };

  name = '';
  phone = '';
  address = '';

  readonly loyaltyWidth = signal('0%');
  readonly driverAvailable = signal(true);
  readonly todayOrdersCount = signal(0);
  readonly menuDishesCount = signal(0);

  readonly restoOrders = signal<RestoOrderRow[]>(
    this.data.initialRestoOrders.map((row) => ({ ...row }))
  );
  readonly deliveryTasks = signal<DeliveryTaskRow[]>(
    this.data.initialDeliveryTasks.map((row) => ({ ...row }))
  );

  readonly avatarLetter = computed(() => {
    const u = this.auth.user();
    return u && u.name ? u.name.charAt(0).toUpperCase() : 'Y';
  });

  readonly roleLabel = computed(() => {
    const u = this.auth.user();
    return u ? this.roleLabels[u.role] : '';
  });

  readonly lastOrderTotal = computed(() => {
    const o = this.orderService.lastOrder();
    if (!o) return '';
    const sum = o.items.reduce((acc, it) => acc + it.p * it.q, 0) + 3;
    return `${sum.toFixed(1)} DT`;
  });

  private timers: ReturnType<typeof setTimeout>[] = [];
  private intervals: ReturnType<typeof setInterval>[] = [];

  ngOnInit(): void {
    const u = this.auth.user();
    if (!u) {
      this.router.navigate(['/login']);
      return;
    }
    this.name = u.name;
    this.phone = u.phone || '';
    this.address = u.address || '';

    if (u.role === 'CLIENT') {
      const t = setTimeout(() => this.loyaltyWidth.set('68%'), 500);
      this.timers.push(t);
    }
    if (u.role === 'RESTAURATEUR') {
      this.animateCounter(18, (val) => this.todayOrdersCount.set(val));
      this.animateCounter(42, (val) => this.menuDishesCount.set(val));
    }
  }

  ngOnDestroy(): void {
    this.timers.forEach((t) => clearTimeout(t));
    this.intervals.forEach((i) => clearInterval(i));
  }

  saveProfile(): void {
    const u = this.auth.user();
    if (!u) return;
    this.auth.saveUser({
      ...u,
      name: this.name,
      phone: this.phone,
      address: this.address,
    });
    this.effects.launchConfetti();
  }

  async logout(): Promise<void> {
    await this.auth.logout();
    await this.router.navigate(['/login']);
  }

  toggleAvailability(): void {
    this.driverAvailable.update((v) => !v);
  }

  advanceRestoOrder(index: number): void {
    let shouldCelebrate = false;
    this.restoOrders.update((rows) =>
      rows.map((row, idx) => {
        if (idx !== index || row.done) return row;
        const newStatus = row.nextLabel;
        if (row.afterLabel) {
          return {
            ...row,
            status: newStatus,
            chipClass: 'ok',
            nextLabel: row.afterLabel,
            afterLabel: '',
          };
        }
        shouldCelebrate = true;
        return {
          ...row,
          status: newStatus,
          chipClass: 'hot',
          done: true,
        };
      })
    );
    if (shouldCelebrate) {
      this.effects.launchConfetti();
    }
  }

  advanceDeliveryTask(index: number): void {
    let shouldCelebrate = false;
    this.deliveryTasks.update((rows) =>
      rows.map((row, idx) => {
        if (idx !== index || row.done) return row;
        const newStatus = row.nextLabel;
        if (row.afterLabel) {
          return {
            ...row,
            status: newStatus,
            chipClass: 'ok',
            nextLabel: row.afterLabel,
            afterLabel: row.afterNextLabel,
            afterNextLabel: '',
          };
        }
        shouldCelebrate = true;
        return {
          ...row,
          status: newStatus,
          chipClass: 'hot',
          done: true,
        };
      })
    );
    if (shouldCelebrate) {
      this.effects.launchConfetti();
    }
  }

  private animateCounter(target: number, setter: (v: number) => void): void {
    let n = 0;
    const step = Math.max(1, target / 50);
    const iv = setInterval(() => {
      n += step;
      if (n >= target) {
        n = target;
        clearInterval(iv);
      }
      setter(Math.round(n));
    }, 30);
    this.intervals.push(iv);
  }
}
