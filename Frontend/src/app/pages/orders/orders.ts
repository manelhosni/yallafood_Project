import { DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Observable, catchError, of, switchMap, throwError, timer } from 'rxjs';
import {
  CommandeRequest,
  CommandeResponse,
  CommandeStatus,
} from '../../models/yalla.models';
import { AuthService } from '../../services/auth.service';
import { httpErrorMessage } from '../../services/http-error-message';
import { OrderService } from '../../services/order.service';

const STATUSES: { value: CommandeStatus; label: string }[] = [
  { value: 'EN_ATTENTE', label: 'En attente' },
  { value: 'ACCEPTEE', label: 'Acceptée' },
  { value: 'EN_PREPARATION', label: 'En préparation' },
  { value: 'PRETE', label: 'Prête' },
  { value: 'EN_LIVRAISON', label: 'En livraison' },
  { value: 'LIVREE', label: 'Livrée' },
  { value: 'ANNULEE', label: 'Annulée' },
];

@Component({
  selector: 'app-orders',
  imports: [DatePipe, FormsModule, RouterLink],
  templateUrl: './orders.html',
  styles: [`
    .status-badge { border-radius: 999px; display: inline-flex; padding: .35rem .75rem; font-size: .82rem; font-weight: 700; }
    .status-pending, .status-cancelled, .status-refused { background: #fff1df; color: #8c4b12; }
    .status-active { background: #e8f2ff; color: #1556a3; }
    .status-done { background: #e6f6ed; color: #176b3a; }
    .order-card { min-width: 0; }
    .order-line { border-bottom: 1px dashed #f1d9bd; }
    .order-actions button { min-height: 40px; }
    @media (max-width: 575.98px) { .order-actions { display: grid !important; grid-template-columns: 1fr; } }
  `],
})
export class OrdersComponent implements OnInit {
  readonly auth = inject(AuthService);
  private readonly orderService = inject(OrderService);
  private readonly destroyRef = inject(DestroyRef);

  readonly orders = signal<CommandeResponse[]>([]);
  readonly loading = signal(true);
  readonly refreshing = signal(false);
  readonly errorMessage = signal('');
  readonly successMessage = signal('');
  readonly searchTerm = signal('');
  readonly statusFilter = signal('');
  readonly editingOrderId = signal<number | null>(null);
  readonly draftQuantities = signal<Record<string, number>>({});
  readonly workingOrderId = signal<number | null>(null);
  readonly statuses = STATUSES;

  readonly filteredOrders = computed(() => {
    const query = this.searchTerm().trim().toLocaleLowerCase();
    const status = this.statusFilter();
    return this.orders().filter((order) => {
      const matchesStatus = !status || order.statut === status;
      const searchable = [
        String(order.id),
        String(order.restaurantId),
        order.clientId,
        order.statut,
        this.statusLabel(order.statut),
      ].join(' ').toLocaleLowerCase();
      return matchesStatus && (!query || searchable.includes(query));
    });
  });

  readonly statistics = computed(() => {
    const orders = this.orders();
    return {
      total: orders.length,
      waiting: orders.filter((order) => order.statut === 'EN_ATTENTE').length,
      active: orders.filter((order) =>
        ['ACCEPTEE', 'EN_PREPARATION', 'PRETE', 'EN_LIVRAISON'].includes(order.statut)
      ).length,
      delivered: orders.filter((order) => order.statut === 'LIVREE').length,
    };
  });

  ngOnInit(): void {
    this.refresh();
    timer(30_000, 30_000)
      .pipe(
        switchMap(() => this.loadCurrentOrders().pipe(
          catchError((error: unknown) => {
            this.errorMessage.set(httpErrorMessage(error, 'Impossible de synchroniser les commandes.'));
            return of(this.orders());
          })
        )),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe((orders) => this.orders.set(orders));
  }

  refresh(): void {
    this.loading.set(this.orders().length === 0);
    this.refreshing.set(this.orders().length > 0);
    this.errorMessage.set('');
    this.loadCurrentOrders()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (orders) => {
          this.orders.set(orders);
          this.loading.set(false);
          this.refreshing.set(false);
        },
        error: (error: unknown) => {
          this.errorMessage.set(httpErrorMessage(error, 'Impossible de récupérer les commandes.'));
          this.loading.set(false);
          this.refreshing.set(false);
        },
      });
  }

  statusLabel(status: CommandeStatus): string {
    return STATUSES.find((item) => item.value === status)?.label ?? status;
  }

  statusClass(status: CommandeStatus): string {
    if (status === 'LIVREE') return 'status-done';
    if (status === 'EN_ATTENTE') return 'status-pending';
    if (status === 'ANNULEE') return 'status-refused';
    return 'status-active';
  }

  canEdit(order: CommandeResponse): boolean {
    const role = this.auth.user()?.role;
    return order.statut === 'EN_ATTENTE' && (role === 'CLIENT' || role === 'ADMIN');
  }

  canCancel(order: CommandeResponse): boolean {
    const role = this.auth.user()?.role;
    return (role === 'CLIENT' || role === 'ADMIN')
      && ['EN_ATTENTE', 'ACCEPTEE'].includes(order.statut);
  }

  nextStatuses(order: CommandeResponse): CommandeStatus[] {
    const role = this.auth.user()?.role;
    if (role === 'RESTAURATEUR') {
      return ({
        EN_ATTENTE: ['ACCEPTEE', 'ANNULEE'],
        ACCEPTEE: ['EN_PREPARATION', 'ANNULEE'],
        EN_PREPARATION: ['PRETE'],
      } as Partial<Record<CommandeStatus, CommandeStatus[]>>)[order.statut] ?? [];
    }
    if (role === 'ADMIN') {
      return ({
        EN_ATTENTE: ['ACCEPTEE', 'ANNULEE'],
        ACCEPTEE: ['EN_PREPARATION', 'ANNULEE'],
        EN_PREPARATION: ['PRETE'],
        PRETE: ['EN_LIVRAISON'],
        EN_LIVRAISON: ['LIVREE'],
      } as Partial<Record<CommandeStatus, CommandeStatus[]>>)[order.statut] ?? [];
    }
    return [];
  }

  startEditing(order: CommandeResponse): void {
    this.editingOrderId.set(order.id);
    this.draftQuantities.set(Object.fromEntries(
      order.lignesCommande.map((line) => [String(line.id), line.quantite])
    ));
    this.errorMessage.set('');
    this.successMessage.set('');
  }

  setDraftQuantity(lineId: number, value: string | number): void {
    const quantity = Number(value);
    if (!Number.isSafeInteger(quantity) || quantity < 0) return;
    this.draftQuantities.update((current) => ({ ...current, [lineId]: quantity }));
  }

  cancelEditing(): void {
    this.editingOrderId.set(null);
    this.draftQuantities.set({});
  }

  saveEdit(order: CommandeResponse): void {
    if (this.workingOrderId()) return;
    const lines = order.lignesCommande
      .map((line) => ({ platId: line.platId, quantite: this.draftQuantities()[line.id] ?? line.quantite }))
      .filter((line) => line.quantite > 0);
    if (!lines.length) {
      this.errorMessage.set('Une commande doit conserver au moins un plat.');
      return;
    }
    const request: CommandeRequest = {
      clientId: order.clientId,
      restaurantId: order.restaurantId,
      mode: order.mode,
      adresseLivraison: order.adresseLivraison ?? '',
      fraisLivraison: order.fraisLivraison,
      lignesCommande: lines,
    };
    this.workingOrderId.set(order.id);
    this.errorMessage.set('');
    this.orderService.update(order.id, request)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (updated) => {
          this.replaceOrder(updated);
          this.successMessage.set(`La commande #${updated.id} a été mise à jour.`);
          this.workingOrderId.set(null);
          this.cancelEditing();
        },
        error: (error: unknown) => {
          this.errorMessage.set(httpErrorMessage(error, 'Impossible de modifier cette commande.'));
          this.workingOrderId.set(null);
        },
      });
  }

  changeStatus(order: CommandeResponse, status: CommandeStatus): void {
    const confirmation = `Confirmer le passage de la commande #${order.id} au statut « ${this.statusLabel(status)} » ?`;
    if (!window.confirm(confirmation) || this.workingOrderId()) return;
    this.workingOrderId.set(order.id);
    this.errorMessage.set('');
    this.successMessage.set('');
    this.orderService.updateStatus(order.id, status)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (updated) => {
          this.replaceOrder(updated);
          this.successMessage.set(`La commande #${updated.id} est maintenant « ${this.statusLabel(updated.statut)} ».`);
          this.workingOrderId.set(null);
        },
        error: (error: unknown) => {
          this.errorMessage.set(httpErrorMessage(error, 'Impossible de modifier le statut de cette commande.'));
          this.workingOrderId.set(null);
        },
      });
  }

  private loadCurrentOrders(): Observable<CommandeResponse[]> {
    const user = this.auth.user();
    if (!user) return throwError(() => new Error('Reconnectez-vous pour consulter les commandes.'));
    if (user.role === 'CLIENT') return this.orderService.listForClient(user.subject);
    if (user.role === 'RESTAURATEUR') return this.orderService.listForRestaurateur();
    if (user.role === 'ADMIN') return this.orderService.listAll();
    return of([]);
  }

  private replaceOrder(updated: CommandeResponse): void {
    this.orders.update((orders) => orders.map((order) => order.id === updated.id ? updated : order));
  }
}
