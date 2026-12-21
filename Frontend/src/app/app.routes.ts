import { Routes } from '@angular/router';
import { CheckoutComponent } from './pages/checkout/checkout';
import { HomeComponent } from './pages/home/home';
import { LoginComponent } from './pages/login/login';
import { OrdersComponent } from './pages/orders/orders';
import { ProfileComponent } from './pages/profile/profile';
import { RestaurantMenuComponent } from './pages/restaurant-menu/restaurant-menu';
import { RestaurantsComponent } from './pages/restaurants/restaurants';
import { TrackingComponent } from './pages/tracking/tracking';
import { authGuard, roleGuard } from './guards/auth.guard';

export const routes: Routes = [
  {
    path: '',
    component: HomeComponent,
    title: 'YallaFood – Livraison de repas en Tunisie',
    data: { showTopbar: true, footer: 'home' },
  },
  {
    path: 'restaurants',
    component: RestaurantsComponent,
    title: 'Restaurants – YallaFood',
    data: { showTopbar: false, footer: 'yf' },
  },
  {
    path: 'restaurant',
    component: RestaurantMenuComponent,
    title: 'Menu – YallaFood',
    data: { showTopbar: false, footer: 'yf' },
  },
  {
    path: 'restaurant/:id',
    component: RestaurantMenuComponent,
    title: 'Menu – YallaFood',
    data: { showTopbar: false, footer: 'yf' },
  },
  {
    path: 'checkout',
    component: CheckoutComponent,
    title: 'Finaliser ma commande – YallaFood',
    canActivate: [authGuard, roleGuard],
    data: { showTopbar: false, footer: 'yf', roles: ['CLIENT'] },
  },
  {
    path: 'orders',
    component: OrdersComponent,
    title: 'Commandes – YallaFood',
    canActivate: [authGuard, roleGuard],
    data: { showTopbar: false, footer: 'yf', roles: ['CLIENT', 'RESTAURATEUR', 'ADMIN'] },
  },
  {
    path: 'login',
    component: LoginComponent,
    title: 'Connexion – YallaFood',
    data: { showTopbar: false, footer: 'none' },
  },
  {
    path: 'profile',
    component: ProfileComponent,
    title: 'Mon profil – YallaFood',
    data: { showTopbar: false, footer: 'none' },
    canActivate: [authGuard],
  },
  {
    path: 'tracking/:id',
    component: TrackingComponent,
    title: 'Suivi de commande – YallaFood',
    canActivate: [authGuard, roleGuard],
    data: { showTopbar: false, footer: 'yf', roles: ['CLIENT', 'RESTAURATEUR', 'ADMIN'] },
  },
  {
    path: 'tracking',
    component: TrackingComponent,
    title: 'Suivi de commande – YallaFood',
    canActivate: [authGuard, roleGuard],
    data: { showTopbar: false, footer: 'yf', roles: ['CLIENT', 'RESTAURATEUR', 'ADMIN'] },
  },
  { path: '**', redirectTo: '' },
];
