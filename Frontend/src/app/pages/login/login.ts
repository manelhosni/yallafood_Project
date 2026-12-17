import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-login',
  templateUrl: './login.html',
})
export class LoginComponent implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  readonly error = signal('');

  ngOnInit(): void {
    if (this.auth.isLoggedIn()) {
      void this.router.navigateByUrl(this.returnUrl());
    }
  }

  async login(): Promise<void> {
    this.error.set('');
    try {
      const redirectUri = new URL('/login', window.location.origin);
      redirectUri.searchParams.set('returnUrl', this.returnUrl());
      await this.auth.login(redirectUri.toString());
    } catch {
      this.error.set('La connexion à Keycloak a échoué. Vérifiez que le serveur est démarré.');
    }
  }

  private returnUrl(): string {
    const requestedUrl = this.route.snapshot.queryParamMap.get('returnUrl');
    return requestedUrl?.startsWith('/') && !requestedUrl.startsWith('//')
      ? requestedUrl
      : '/profile';
  }
}
