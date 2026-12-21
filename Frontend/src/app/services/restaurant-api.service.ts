import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { RestaurantRecord } from '../models/yalla.models';
import { API_BASE_URL } from './api.config';

@Injectable({ providedIn: 'root' })
export class RestaurantApiService {
  private readonly http = inject(HttpClient);

  getRestaurants(): Observable<RestaurantRecord[]> {
    return this.http.get<RestaurantRecord[]>(`${API_BASE_URL}/restaurants`);
  }
}
