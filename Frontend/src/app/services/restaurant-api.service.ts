import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { RestaurantRecord } from '../models/yalla.models';

@Injectable({ providedIn: 'root' })
export class RestaurantApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = 'http://localhost:8087';

  getRestaurants(): Observable<RestaurantRecord[]> {
    return this.http.get<RestaurantRecord[]>(`${this.apiUrl}/restaurants`);
  }

}
