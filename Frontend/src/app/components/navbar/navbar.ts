import { DatePipe } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Component, DestroyRef, HostListener, effect, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { EMPTY, catchError, forkJoin, switchMap, timer } from 'rxjs';
import { NotificationRecord } from '../../models/yalla.models';
import { AuthService } from '../../services/auth.service';
import { CartService } from '../../services/cart.service';
import { httpErrorMessage } from '../../services/http-error-message';
import { NotificationService } from '../../services/notification.service';

@Component({
  selector: 'app-navbar',
  imports: [DatePipe, RouterLink, RouterLinkActive],
  template: `
    <nav class="navbar navbar-expand-lg" id="nav" [class.scrolled]="scrolled()">
      <div class="container">
        <a class="navbar-brand" routerLink="/" (click)="closeMenu()">
          <img class="yf-logo" src="img/logo.png" alt="YallaFood" />
        </a>
        <button
          class="navbar-toggler border-0"
          type="button"
          aria-controls="navmenu"
          [attr.aria-expanded]="menuOpen()"
          aria-label="Toggle navigation"
          (click)="toggleMenu()"
        >
          <i class="fas fa-bars" style="color:var(--primary);font-size:1.35rem"></i>
        </button>
        <div class="collapse navbar-collapse" id="navmenu" [class.show]="menuOpen()">
          <ul class="navbar-nav mx-auto">
            <li class="nav-item">
              <a
                class="nav-link"
                routerLink="/"
                routerLinkActive="active"
                [routerLinkActiveOptions]="{ exact: true }"
                (click)="closeMenu()"
              >Accueil</a>
            </li>
            <li class="nav-item">
              <a class="nav-link" routerLink="/orders" routerLinkActive="active" (click)="closeMenu()">Commandes</a>
            </li>
            <li class="nav-item">
              <a
                class="nav-link"
                routerLink="/restaurants"
                routerLinkActive="active"
                (click)="closeMenu()"
              >Restaurants</a>
            </li>
            <li class="nav-item">
              <a
                class="nav-link"
                routerLink="/tracking"
                routerLinkActive="active"
                (click)="closeMenu()"
              >Suivi</a>
            </li>
          </ul>
          <a
            routerLink="/checkout"
            class="nav-cart position-relative me-3"
            title="Panier"
            (click)="closeMenu()"
          >
            <i class="fas fa-bag-shopping fa-lg" style="color:var(--primary)"></i>
            @if (cart.itemCount() > 0) {
              <span
                class="yf-chip hot"
                id="cartN"
                style="position:absolute;top:-12px;right:-16px;padding:1px 7px"
              >{{ cart.itemCount() }}</span>
            }
          </a>
          @if (auth.isLoggedIn()) {
            <div class="notification-menu position-relative me-3">
              <button
                type="button"
                class="nav-link notification-trigger position-relative"
                aria-label="Notifications"
                [attr.aria-expanded]="notificationsOpen()"
                (click)="toggleNotifications()"
              >
                <i class="fas fa-bell fa-lg" style="color:var(--primary)"></i>
                @if (unreadCount() > 0) {
                  <span class="yf-chip hot notification-badge">
                    {{ unreadCount() > 99 ? '99+' : unreadCount() }}
                  </span>
                }
              </button>
              @if (notificationsOpen()) {
                <section class="notification-panel yf-card position-absolute end-0 mt-2" aria-label="Mes notifications">
                  <header class="notification-panel-header">
                    <h2 class="h5 mb-0">Notifications</h2>
                    <button type="button" class="btn-red notification-refresh" [disabled]="notificationsLoading()"
                      (click)="refreshNotifications()">
                      <i class="fas fa-rotate" [class.fa-spin]="notificationsLoading()"></i> Actualiser
                    </button>
                  </header>
                  @if (unreadCount() > 0) {
                    <button type="button" class="btn-red notification-mark-all" [disabled]="markingAllNotifications()"
                      (click)="markAllAsRead()">
                      {{ markingAllNotifications() ? 'Mise à jour…' : 'Tout marquer comme lu' }}
                    </button>
                  }
                  @if (notificationsLoading()) {
                    <p class="text-muted mb-2" role="status">Chargement…</p>
                  }
                  @if (notificationError()) {
                    <p class="text-danger mb-2" role="alert">{{ notificationError() }}</p>
                  }
                  @if (!notificationsLoading() && !notificationError() && notifications().length === 0) {
                    <p class="text-muted mb-0 notification-empty">Aucune notification.</p>
                  }
                  <div class="notification-items">
                    @for (notification of notifications(); track notification.id) {
                      <article class="notification-entry py-2" [class.unread]="!notification.lu">
                        <div class="notification-entry-main">
                          @if (!notification.lu) {
                            <span class="notification-unread-dot" aria-label="Non lue"></span>
                          }
                          <div class="notification-copy">
                            <button type="button" class="notification-title" (click)="openNotification(notification)">
                              {{ notification.titre }}
                            </button>
                            <p class="mb-1">{{ notification.message }}</p>
                            <small class="text-muted" [title]="notification.dateCreation | date:'medium'">
                              {{ relativeDate(notification.dateCreation) }}
                            </small>
                          </div>
                        </div>
                        <div class="notification-actions">
                          @if (!notification.lu) {
                            <button type="button" class="notification-action" aria-label="Marquer comme lue"
                              title="Marquer comme lue" [disabled]="markingNotificationId() === notification.id"
                              (click)="markAsRead(notification)">
                              <i class="fas fa-check" aria-hidden="true"></i>
                            </button>
                          }
                          <button type="button" class="notification-action notification-delete"
                            aria-label="Supprimer la notification" title="Supprimer"
                            [disabled]="deletingNotificationId() === notification.id"
                            (click)="deleteNotification(notification)">
                            <i class="fas fa-trash" aria-hidden="true"></i>
                          </button>
                        </div>
                      </article>
                    }
                  </div>
                  @if (notificationHasMore()) {
                    <button
                      type="button"
                      class="btn-red mt-2"
                      [disabled]="loadingMoreNotifications()"
                      (click)="loadMoreNotifications()"
                    >
                      {{ loadingMoreNotifications() ? 'Chargement…' : 'Charger plus' }}
                    </button>
                  }
                </section>
              }
            </div>
            <a routerLink="/profile" class="nav-link nav-cta" (click)="closeMenu()">
              <i class="fas fa-circle-user me-1"></i>{{ auth.firstName() }}
            </a>
          } @else {
            <a routerLink="/login" class="nav-link nav-cta" (click)="closeMenu()">
              <i class="fas fa-user me-1"></i>Connexion
            </a>
          }
        </div>
      </div>
    </nav>
  `,
  styles: [`
    .notification-trigger {
      border: 0;
      background: transparent;
      padding: .5rem;
    }

    .notification-badge {
      position: absolute;
      top: -3px;
      right: -5px;
      padding: 1px 6px;
      font-size: .7rem;
    }

    .notification-panel {
      z-index: 1080;
      top: 100%;
      width: min(420px, calc(100vw - 2rem));
      min-width: 0;
      max-height: 420px;
      display: flex;
      flex-direction: column;
      padding: 1rem;
      overflow: visible;
      box-shadow: 0 12px 32px rgb(34 24 16 / 18%);
    }

    .notification-panel-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: .75rem;
      flex: 0 0 auto;
      margin-bottom: .5rem;
    }

    .notification-refresh {
      min-height: 32px;
      padding: .35rem .7rem;
      font-size: .78rem;
      white-space: nowrap;
    }

    .notification-mark-all {
      align-self: flex-start;
      margin-bottom: .5rem;
      padding: .35rem .7rem;
      font-size: .78rem;
    }

    .notification-items {
      min-height: 0;
      flex: 1 1 auto;
      overflow-y: auto;
      overscroll-behavior: contain;
      scrollbar-width: thin;
    }

    .notification-empty {
      flex: 0 0 auto;
      padding: .5rem 0;
    }

    .notification-entry {
      display: flex;
      align-items: flex-start;
      justify-content: space-between;
      gap: .6rem;
      border-bottom: 1px solid #f1d9bd;
    }

    .notification-entry.unread {
      border-left: 3px solid var(--primary);
      padding-left: .65rem;
    }

    .notification-title {
      border: 0;
      background: transparent;
      color: inherit;
      font-weight: 700;
      padding: 0;
      text-align: left;
    }

    .notification-entry-main {
      display: flex;
      min-width: 0;
      align-items: flex-start;
      gap: .55rem;
      flex: 1 1 auto;
    }

    .notification-copy { min-width: 0; overflow-wrap: anywhere; }
    .notification-copy p { margin-top: .2rem; }
    .notification-unread-dot {
      width: .55rem;
      height: .55rem;
      margin-top: .45rem;
      border-radius: 50%;
      background: var(--primary);
      flex: 0 0 auto;
    }

    .notification-actions { display: flex; flex: 0 0 auto; gap: .25rem; }
    .notification-action {
      display: grid;
      width: 30px;
      height: 30px;
      place-items: center;
      border: 1px solid #f1d9bd;
      border-radius: 50%;
      background: #fff;
      color: var(--primary);
    }
    .notification-action:disabled { opacity: .5; }
    .notification-delete { color: #9c3d31; }
    @media (max-width: 991.98px) {
      .notification-panel {
        left: 0;
        right: auto !important;
      }
    }
  `],
})
export class NavbarComponent {
  readonly cart = inject(CartService);
  readonly auth = inject(AuthService);
  private readonly notificationService = inject(NotificationService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly router = inject(Router);

  readonly scrolled = signal(false);
  readonly menuOpen = signal(false);
  readonly notificationsOpen = signal(false);
  readonly notifications = signal<NotificationRecord[]>([]);
  readonly unreadCount = signal(0);
  readonly notificationsLoading = signal(false);
  readonly loadingMoreNotifications = signal(false);
  readonly notificationError = signal('');
  readonly markingNotificationId = signal<string | null>(null);
  readonly deletingNotificationId = signal<string | null>(null);
  readonly markingAllNotifications = signal(false);
  readonly notificationHasMore = signal(false);

  private activeSubject: string | null | undefined;
  private requestGeneration = 0;
  private readonly authEffect = effect((onCleanup) => {
    const subject = this.auth.user()?.subject ?? null;
    if (subject === this.activeSubject) return;
    this.activeSubject = subject;
    this.requestGeneration++;
    this.notifications.set([]);
    this.unreadCount.set(0);
    this.notificationError.set('');
    this.notificationsLoading.set(false);
    this.notificationHasMore.set(false);
    this.notificationsPage.set(0);
    this.loadingMoreNotifications.set(false);
    this.markingNotificationId.set(null);
    this.markingAllNotifications.set(false);
    this.notificationsOpen.set(false);
    if (subject) {
      this.refreshNotifications();
      const polling = timer(30_000, 30_000)
        .pipe(
          switchMap(() => this.notificationService.unreadCount(
            this.auth.user()?.role ?? 'CLIENT', subject
          ).pipe(
            catchError((error: unknown) => {
              if (this.auth.user()?.subject === subject) {
                this.notificationError.set(
                  httpErrorMessage(error, 'Impossible de synchroniser les notifications.')
                );
              }
              return EMPTY;
            })
          ))
        )
        .subscribe((count) => {
          if (this.auth.user()?.subject !== subject) return;
          this.unreadCount.set(count);
          if (this.notificationsOpen()) this.refreshNotifications();
        });
      onCleanup(() => polling.unsubscribe());
    }
  });

  @HostListener('window:scroll')
  onScroll(): void {
    this.scrolled.set(window.scrollY > 60);
  }

  toggleMenu(): void {
    this.menuOpen.update((open) => !open);
  }

  closeMenu(): void {
    this.menuOpen.set(false);
  }

  toggleNotifications(): void {
    const opening = !this.notificationsOpen();
    this.notificationsOpen.set(opening);
    if (opening) this.refreshNotifications();
  }

  @HostListener('document:click', ['$event'])
  closeOnOutsideClick(event: MouseEvent): void {
    if (!this.notificationsOpen() || !(event.target instanceof Element)) return;
    if (!event.target.closest('.notification-menu')) this.notificationsOpen.set(false);
  }

  refreshNotifications(): void {
    const subject = this.auth.user()?.subject;
    if (!subject) return;

    const generation = ++this.requestGeneration;
    this.notificationsLoading.set(true);
    this.notificationError.set('');
    this.notificationsPage.set(0);
    forkJoin({
      page: this.notificationService.listForUser(this.auth.user()?.role ?? 'CLIENT', subject, 0, 10),
      unreadCount: this.notificationService.unreadCount(this.auth.user()?.role ?? 'CLIENT', subject),
    })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: ({ page, unreadCount }) => {
          if (generation !== this.requestGeneration || this.auth.user()?.subject !== subject) return;
          this.notifications.set(page.content);
          this.unreadCount.set(unreadCount);
          this.notificationHasMore.set(page.number + 1 < page.totalPages);
          this.notificationsLoading.set(false);
        },
        error: (error: unknown) => {
          if (generation !== this.requestGeneration || this.auth.user()?.subject !== subject) return;
          this.notificationError.set(
            httpErrorMessage(error, 'Impossible de récupérer les notifications.')
          );
          this.notificationsLoading.set(false);
        },
      });
  }

  loadMoreNotifications(): void {
    const subject = this.auth.user()?.subject;
    if (!subject || !this.notificationHasMore() || this.loadingMoreNotifications()) return;

    const generation = this.requestGeneration;
    const page = this.notificationsPage() + 1;
    this.loadingMoreNotifications.set(true);
    this.notificationService
      .listForUser(this.auth.user()?.role ?? 'CLIENT', subject, page, 10)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (result) => {
          if (generation !== this.requestGeneration || this.auth.user()?.subject !== subject) return;
          this.notifications.update((current) => [...current, ...result.content]);
          this.notificationsPage.set(result.number);
          this.notificationHasMore.set(result.number + 1 < result.totalPages);
          this.loadingMoreNotifications.set(false);
        },
        error: (error: unknown) => {
          if (generation !== this.requestGeneration || this.auth.user()?.subject !== subject) return;
          this.notificationError.set(
            httpErrorMessage(error, 'Impossible de charger davantage de notifications.')
          );
          this.loadingMoreNotifications.set(false);
        },
      });
  }

  openNotification(notification: NotificationRecord): void {
    if (notification.lu) {
      this.navigateToNotification(notification);
      return;
    }
    this.markAsRead(notification, true);
  }

  markAsRead(notification: NotificationRecord, openAfter = false): void {
    const subject = this.auth.user()?.subject;
    if (!subject || notification.lu || this.markingNotificationId()) return;

    this.markingNotificationId.set(notification.id);
    this.notificationError.set('');
    this.notificationService
      .markAsRead(notification.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          if (this.auth.user()?.subject !== subject) return;
          this.markingNotificationId.set(null);
          if (openAfter) this.navigateToNotification(notification);
          this.refreshNotifications();
        },
        error: (error: unknown) => {
          if (this.auth.user()?.subject !== subject) return;
          this.notificationError.set(
            httpErrorMessage(error, 'Impossible de modifier cette notification.')
          );
          this.markingNotificationId.set(null);
        },
      });
  }

  markAllAsRead(): void {
    const subject = this.auth.user()?.subject;
    if (!subject || this.markingAllNotifications()) return;

    this.markingAllNotifications.set(true);
    this.notificationError.set('');
    const onComplete = (): void => {
      if (this.auth.user()?.subject !== subject) return;
      this.markingAllNotifications.set(false);
      this.refreshNotifications();
    };
    const onError = (error: unknown): void => {
      if (this.auth.user()?.subject !== subject) return;
      this.notificationError.set(
        httpErrorMessage(error, 'Impossible de marquer les notifications comme lues.')
      );
      this.markingAllNotifications.set(false);
    };

    this.notificationService.markAllAsRead()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: onComplete, error: onError });
  }

  deleteNotification(notification: NotificationRecord): void {
    if (this.deletingNotificationId()) return;
    if (!window.confirm(`Supprimer la notification « ${notification.titre} » ?`)) return;

    const subject = this.auth.user()?.subject;
    if (!subject) return;
    this.deletingNotificationId.set(notification.id);
    this.notificationError.set('');
    this.notificationService
      .delete(notification.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          if (this.auth.user()?.subject !== subject) return;
          this.notifications.update((current) => current.filter((item) => item.id !== notification.id));
          if (!notification.lu) this.unreadCount.update((count) => Math.max(0, count - 1));
          this.deletingNotificationId.set(null);
        },
        error: (error: unknown) => {
          if (this.auth.user()?.subject !== subject) return;
          this.notificationError.set(
            httpErrorMessage(error, 'Impossible de supprimer cette notification.')
          );
          this.deletingNotificationId.set(null);
        },
      });
  }

  relativeDate(value: string): string {
    const date = new Date(value);
    const elapsed = Date.now() - date.getTime();
    if (!Number.isFinite(elapsed) || elapsed < 0) return 'Date indisponible';
    const minutes = Math.floor(elapsed / 60_000);
    if (minutes < 1) return 'À l’instant';
    if (minutes < 60) return `Il y a ${minutes} min`;
    const hours = Math.floor(minutes / 60);
    if (hours < 24) return `Il y a ${hours} h`;
    const days = Math.floor(hours / 24);
    if (days < 7) return `Il y a ${days} j`;
    return new Intl.DateTimeFormat('fr-FR', { dateStyle: 'medium' }).format(date);
  }

  private navigateToNotification(notification: NotificationRecord): void {
    if (notification.referenceId && notification.type.startsWith('COMMANDE_')) {
      void this.router.navigate(['/tracking', notification.referenceId]);
    }
  }

  private readonly notificationsPage = signal(0);
}
