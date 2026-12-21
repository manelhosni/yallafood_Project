import { computed, Injectable, signal } from '@angular/core';
import Keycloak, { KeycloakInstance } from 'keycloak-js';
import { UserProfile, UserRole } from '../models/yalla.models';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly keycloak: KeycloakInstance = new Keycloak({
    url: 'http://localhost:8089',
    realm: 'yallafood',
    clientId: 'yallafood-frontend',
  });
  private readonly state = signal<UserProfile | null>(null);

  readonly user = this.state.asReadonly();
  readonly isLoggedIn = computed(() => this.state() !== null);
  readonly firstName = computed(() => {
    const user = this.state();
    return user ? user.name.split(' ')[0] : '';
  });

  async initialize(): Promise<void> {
    this.keycloak.onAuthSuccess = () => this.refreshProfile();
    this.keycloak.onAuthRefreshSuccess = () => this.refreshProfile();
    this.keycloak.onAuthLogout = () => this.state.set(null);

    try {
      const authenticated = await this.keycloak.init({
        onLoad: 'check-sso',
        pkceMethod: 'S256',
        checkLoginIframe: false,
        silentCheckSsoRedirectUri: `${window.location.origin}/silent-check-sso.html`,
      });
      if (authenticated) {
        this.refreshProfile();
      }
    } catch (error) {
      console.error(
        'Initialisation de Keycloak impossible. Le site reste accessible, mais la connexion nécessite Keycloak.',
        error
      );
    }
  }

  async login(redirectUri = `${window.location.origin}/profile`): Promise<void> {
    await this.keycloak.login({ redirectUri });
  }

  async logout(): Promise<void> {
    this.state.set(null);
    await this.keycloak.logout({ redirectUri: `${window.location.origin}/` });
  }

  async getAccessToken(): Promise<string | null> {
    if (!this.keycloak.authenticated) {
      return null;
    }
    await this.keycloak.updateToken(30);
    return this.keycloak.token ?? null;
  }

  saveUser(profile: UserProfile): void {
    if (this.keycloak.authenticated) {
      this.state.set({ ...profile });
    }
  }

  private refreshProfile(): void {
    const token = this.keycloak.tokenParsed;
    if (!token || !this.keycloak.authenticated) {
      this.state.set(null);
      return;
    }
    const subject = token.sub;
    if (!subject) {
      this.state.set(null);
      return;
    }

    const roles = this.keycloak.realmAccess?.roles ?? [];
    const role: UserRole = roles.includes('ADMIN')
      ? 'ADMIN'
      : roles.includes('RESTAURATEUR')
        ? 'RESTAURATEUR'
        : roles.includes('LIVREUR')
          ? 'LIVREUR'
          : 'CLIENT';

    this.state.set({
      subject,
      name: token['name'] ?? token['preferred_username'] ?? 'Utilisateur YallaFood',
      email: token['email'] ?? '',
      phone: '',
      role,
    });
  }
}
