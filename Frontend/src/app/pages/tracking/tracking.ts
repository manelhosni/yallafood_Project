import { DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Observable, Subject, catchError, map, of, switchMap, throwError, timer } from 'rxjs';
import { CommandeResponse } from '../../models/yalla.models';
import { AuthService } from '../../services/auth.service';
import { httpErrorMessage } from '../../services/http-error-message';
import { OrderService } from '../../services/order.service';

@Component({
  selector: 'app-tracking',
  imports: [DatePipe, RouterLink],
  templateUrl: './tracking.html',
})
export class TrackingComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly auth = inject(AuthService);
  private readonly orderService = inject(OrderService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly reloadOrder = new Subject<string | null>();

  readonly order = signal<CommandeResponse | null>(null);
  readonly loading = signal(true);
  readonly errorMessage = signal('');

  readonly steps = [
    { status: 'EN_ATTENTE', label: 'En attente', icon: 'fas fa-receipt' },
    { status: 'ACCEPTEE', label: 'Acceptée', icon: 'fas fa-circle-check' },
    { status: 'EN_PREPARATION', label: 'En préparation', icon: 'fas fa-fire-burner' },
    { status: 'PRETE', label: 'Prête', icon: 'fas fa-box' },
    { status: 'EN_LIVRAISON', label: 'En livraison', icon: 'fas fa-motorcycle' },
    { status: 'LIVREE', label: 'Livrée', icon: 'fas fa-house' },
  ] as const;

  readonly statusIndex = computed(() => {
    const status = this.order()?.statut;
    return status ? this.steps.findIndex((step) => step.status === status) : -1;
  });
  readonly progressPercent = computed(() => {
    const index = this.statusIndex();
    return index < 0 ? 0 : (index / (this.steps.length - 1)) * 100;
  });
  readonly fillWidth = computed(() => `${this.progressPercent()}%`);
  readonly riderLeft = computed(() => `${4 + this.progressPercent() * 0.88}%`);

  ngOnInit(): void {
    this.reloadOrder
      .pipe(
        switchMap((id) => {
          this.loading.set(true);
          this.errorMessage.set('');
          return this.requestOrder(id).pipe(
            catchError((error: unknown) => {
              this.errorMessage.set(httpErrorMessage(error, 'Impossible de charger cette commande.'));
              return of(null);
            })
          );
        }),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe((order) => {
        this.order.set(order);
        this.loading.set(false);
      });

    this.route.paramMap
      .pipe(
        map((params) => params.get('id')),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe((id) => this.reloadOrder.next(id));

    timer(15_000, 15_000)
      .pipe(
        switchMap(() => this.requestOrder(this.route.snapshot.paramMap.get('id')).pipe(
          catchError((error: unknown) => {
            this.errorMessage.set(httpErrorMessage(error, 'Impossible de synchroniser cette commande.'));
            return of(null);
          })
        )),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe((order) => {
        if (order) {
          this.order.set(order);
          this.errorMessage.set('');
        }
      });
  }

  refresh(): void {
    const id = this.order()?.id;
    this.reloadOrder.next(id === undefined ? null : String(id));
  }

  isStepComplete(index: number): boolean {
    return this.statusIndex() >= 0 && index <= this.statusIndex();
  }

  private requestOrder(id: string | null): Observable<CommandeResponse | null> {
    const subject = this.auth.user()?.subject;
    if (!subject) {
      return throwError(
        () => new Error('Votre session est indisponible. Reconnectez-vous pour consulter vos commandes.')
      );
    }

    if (id !== null) {
      const orderId = Number(id);
      if (!Number.isSafeInteger(orderId) || orderId <= 0) {
        return throwError(() => new Error('Identifiant de commande invalide.'));
      }
      return this.orderService.getById(orderId);
    }

    const user = this.auth.user();
    const orders = user?.role === 'RESTAURATEUR'
      ? this.orderService.listForRestaurateur()
      : user?.role === 'ADMIN'
        ? this.orderService.listAll()
        : this.orderService.listForClient(subject);
    return orders.pipe(map((items) => items[0] ?? null));
  }
}
