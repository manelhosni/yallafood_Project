import { HttpErrorResponse } from '@angular/common/http';
import { DestroyRef, Component, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { EMPTY, catchError, interval, startWith, switchMap } from 'rxjs';
import { RestaurantRecord } from '../../models/yalla.models';
import { RestaurantApiService } from '../../services/restaurant-api.service';

@Component({
  selector: 'app-restaurants',
  imports: [RouterLink],
  templateUrl: './restaurants.html',
})
export class RestaurantsComponent implements OnInit {
  private readonly restaurantApi = inject(RestaurantApiService);
  private readonly destroyRef = inject(DestroyRef);

  readonly restaurants = signal<RestaurantRecord[]>([]);
  readonly loading = signal(true);
  readonly error = signal('');

  imageForRestaurant(id: number): string {
    const imageIndex = (Math.abs(id) % 6) + 1;
    return `img/menu/${imageIndex}.jpg`;
  }

  ngOnInit(): void {
    interval(60_000)
      .pipe(
        startWith(0),
        switchMap(() =>
          this.restaurantApi.getRestaurants().pipe(
            catchError((error: unknown) => {
              this.error.set(this.errorMessage(error));
              this.loading.set(false);
              return EMPTY;
            })
          )
        ),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe((restaurants) => {
        this.restaurants.set(restaurants);
        this.error.set('');
        this.loading.set(false);
      });
  }

  private errorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      return `Impossible de charger les restaurants (HTTP ${error.status}).`;
    }
    return 'Impossible de charger les restaurants.';
  }
}
