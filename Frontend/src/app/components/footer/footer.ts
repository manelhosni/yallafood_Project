import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-footer',
  imports: [RouterLink],
  template: `
    <footer class="yf-foot">
      <img class="rd" src="img/rider.png" alt="" />
      <div class="container">
        <div class="row g-4">
          <div class="col-lg-4">
            <img class="logo" src="img/logo.png" alt="YallaFood" />
            <p>
              La plateforme tunisienne qui relie clients, restaurateurs et livreurs :
              commandez, préparez et livrez en toute simplicité.
            </p>
            <div class="soc">
              <a href="#" (click)="$event.preventDefault()"><i class="fab fa-facebook-f"></i></a>
              <a href="#" (click)="$event.preventDefault()"><i class="fab fa-instagram"></i></a>
              <a href="#" (click)="$event.preventDefault()"><i class="fab fa-tiktok"></i></a>
              <a href="#" (click)="$event.preventDefault()"><i class="fab fa-whatsapp"></i></a>
            </div>
          </div>
          <div class="col-6 col-lg-2">
            <h6>Navigation</h6>
            <a routerLink="/">Accueil</a>
            <a routerLink="/restaurants">Restaurants</a>
            <a routerLink="/checkout">Mon panier</a>
            <a routerLink="/tracking">Suivi de commande</a>
          </div>
          <div class="col-6 col-lg-3">
            <h6>Mon compte</h6>
            <a routerLink="/login">Connexion</a>
            <a routerLink="/login" [queryParams]="{ tab: 'up' }">Inscription</a>
            <a routerLink="/profile">Mon profil</a>
            <a routerLink="/login">Devenir partenaire</a>
          </div>
          <div class="col-lg-3">
            <h6>Contact</h6>
            <p class="mb-2"><i class="fas fa-location-dot text-warning me-2"></i>Tunis, Tunisie</p>
            <p class="mb-2"><i class="fas fa-phone text-warning me-2"></i>+216 70 000 000</p>
            <p class="mb-2"><i class="fas fa-envelope text-warning me-2"></i>hello&#64;yallafood.tn</p>
            <p><i class="fas fa-clock text-warning me-2"></i>Tous les jours, 10h – 23h30</p>
          </div>
        </div>
        <div class="cp">
          © 2026 <b style="color:var(--amber)">YallaFood</b> — Fait avec
          <i class="fas fa-heart" style="color:var(--primary)"></i> en Tunisie · Yalla, on y va !
        </div>
      </div>
    </footer>
  `,
})
export class FooterComponent {}
