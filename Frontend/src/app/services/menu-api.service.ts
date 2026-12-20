import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { forkJoin, map, Observable, switchMap } from 'rxjs';
import { CompleteMenuRecord, MenuRecord } from '../models/yalla.models';

interface MenuListResponse {
  menus: MenuRecord[];
}

interface CompleteMenuResponse {
  menu: CompleteMenuRecord;
}

@Injectable({ providedIn: 'root' })
export class MenuApiService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = 'http://localhost:8087';

  dishImageUrl(imageUrl: string | null): string {
    const path = imageUrl?.trim();
    if (!path) return 'img/menu/1.jpg';

    if (/^https?:\/\//i.test(path)) return path;
    return `${this.apiUrl}/${path.replace(/^\/+/, '')}`;
  }

  menuImageUrl(imageUrl: string | null): string {
    return this.dishImageUrl(imageUrl);
  }

  getActiveMenusForRestaurant(restaurantId: number): Observable<CompleteMenuRecord[]> {
    return this.http
      .get<MenuListResponse>(`${this.apiUrl}/menus`, { params: { restaurantId } })
      .pipe(
        map((response) =>
          (response.menus ?? []).filter((menu) => menu.statut === 'ACTIF')
        ),
        switchMap((menus) =>
          menus.length
            ? forkJoin(
                menus.map((menu) =>
                  this.http
                    .get<CompleteMenuResponse>(`${this.apiUrl}/menus/${menu.id}/complet`)
                    .pipe(map((response) => response.menu))
                )
              )
            : [[]]
        )
      );
  }
}
