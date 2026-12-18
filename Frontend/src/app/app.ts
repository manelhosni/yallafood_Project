import { AfterViewInit, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { FooterComponent } from './components/footer/footer';
import { HomeFooterComponent } from './components/home-footer/home-footer';
import { NavbarComponent } from './components/navbar/navbar';
import { PreloaderComponent } from './components/preloader/preloader';
import { EffectsService } from './services/effects.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, PreloaderComponent, NavbarComponent, FooterComponent, HomeFooterComponent],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App implements AfterViewInit {
  private readonly router = inject(Router);
  private readonly activatedRoute = inject(ActivatedRoute);
  private readonly effects = inject(EffectsService);
  private readonly destroyRef = inject(DestroyRef);

  readonly showTopbar = signal(true);
  readonly footerMode = signal<'home' | 'yf' | 'none'>('home');

  constructor() {
    this.router.events
      .pipe(
        filter((e): e is NavigationEnd => e instanceof NavigationEnd),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe(() => {
        let current: ActivatedRoute | null = this.activatedRoute;
        while (current?.firstChild) {
          current = current.firstChild;
        }
        const data = current?.snapshot.data ?? {};
        this.showTopbar.set(Boolean(data['showTopbar']));
        this.footerMode.set((data['footer'] as 'home' | 'yf' | 'none') ?? 'none');
        this.effects.initOrRefreshAos();
      });
  }

  ngAfterViewInit(): void {
    this.effects.initOrRefreshAos();
  }
}
