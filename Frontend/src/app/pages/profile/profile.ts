import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, DestroyRef, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { TiltDirective } from '../../directives/tilt.directive';
import {
  CommandeResponse,
  CommandeStatus,
  DeliveryTaskRow,
  RestoOrderRow,
  UserRole,
} from '../../models/yalla.models';
import { AuthService } from '../../services/auth.service';
import { DataService } from '../../services/data.service';
import { EffectsService } from '../../services/effects.service';
import { httpErrorMessage } from '../../services/http-error-message';
import { OrderService } from '../../services/order.service';

@Component({
  selector: 'app-profile',
  imports: [DatePipe, DecimalPipe, FormsModule, RouterLink, TiltDirective],
  templateUrl: './profile.html',
})
export class ProfileComponent implements OnInit, OnDestroy {
  readonly auth = inject(AuthService);
  readonly orderService = inject(OrderService);
  private readonly data = inject(DataService);
  private readonly effects = inject(EffectsService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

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
  readonly clientOrders = signal<CommandeResponse[]>([]);
  readonly ordersLoading = signal(false);
  readonly ordersError = signal('');
  readonly orderActionMessage = signal('');
  readonly detailsOrderId = signal<number | null>(null);
  readonly selectedOrder = signal<CommandeResponse | null>(null);
  readonly detailsLoading = signal(false);
  readonly detailsError = signal('');
  readonly cancellingOrderId = signal<number | null>(null);

  readonly avatarLetter = computed(() => {
    const u = this.auth.user();
    return u && u.name ? u.name.charAt(0).toUpperCase() : 'Y';
  });

  readonly roleLabel = computed(() => {
    const u = this.auth.user();
    return u ? this.roleLabels[u.role] : '';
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
    if (u.role === 'CLIENT') this.loadOrders(u.subject);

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

  loadOrders(clientId: string): void {
    this.ordersLoading.set(true);
    this.ordersError.set('');
    this.orderService
      .listForClient(clientId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (orders) => {
          this.clientOrders.set(orders);
          this.ordersLoading.set(false);
        },
        error: (error: unknown) => {
          this.ordersError.set(httpErrorMessage(error, 'Impossible de charger vos commandes.'));
          this.ordersLoading.set(false);
        },
      });
  }

  toggleOrderDetails(orderId: number): void {
    if (this.detailsOrderId() === orderId) {
      this.detailsOrderId.set(null);
      this.selectedOrder.set(null);
      this.detailsError.set('');
      return;
    }

    this.detailsOrderId.set(orderId);
    this.selectedOrder.set(null);
    this.detailsLoading.set(true);
    this.detailsError.set('');
    this.orderService
      .getById(orderId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (order) => {
          this.selectedOrder.set(order);
          this.detailsLoading.set(false);
        },
        error: (error: unknown) => {
          this.selectedOrder.set(null);
          this.detailsError.set(httpErrorMessage(error, 'Impossible de charger cette commande.'));
          this.detailsLoading.set(false);
        },
      });
  }

  canCancel(status: CommandeStatus): boolean {
    return status === 'EN_ATTENTE' || status === 'ACCEPTEE';
  }

  cancelOrder(order: CommandeResponse): void {
    if (!this.canCancel(order.statut) || this.cancellingOrderId() !== null) return;
    if (!window.confirm(`Annuler la commande #${order.id} ?`)) return;

    this.cancellingOrderId.set(order.id);
    this.orderActionMessage.set('');
    this.ordersError.set('');
    this.orderService
      .updateStatus(order.id, 'ANNULEE')
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (updatedOrder) => {
          this.clientOrders.update((orders) =>
            orders.map((current) => current.id === updatedOrder.id ? updatedOrder : current)
          );
          if (this.selectedOrder()?.id === updatedOrder.id) {
            this.selectedOrder.set(updatedOrder);
          }
          this.orderActionMessage.set(`La commande #${updatedOrder.id} a été annulée.`);
          this.cancellingOrderId.set(null);
        },
        error: (error: unknown) => {
          this.ordersError.set(httpErrorMessage(error, 'Impossible d’annuler cette commande.'));
          this.cancellingOrderId.set(null);
        },
      });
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
