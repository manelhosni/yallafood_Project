import { Component, HostListener, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { CartService } from '../../services/cart.service';

@Component({
  selector: 'app-navbar',
  imports: [RouterLink, RouterLinkActive],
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
})
export class NavbarComponent {
  readonly cart = inject(CartService);
  readonly auth = inject(AuthService);

  readonly scrolled = signal(false);
  readonly menuOpen = signal(false);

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
}
