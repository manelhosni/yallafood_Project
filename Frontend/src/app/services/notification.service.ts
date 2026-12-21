import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable, map } from 'rxjs';
import { Notification, NotificationPage } from '../models/yalla.models';
import { API_BASE_URL } from './api.config';

@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly http = inject(HttpClient);

  listForUser(
    role: string,
    userId: string,
    page = 0,
    size = 10,
    unreadOnly = false
  ): Observable<NotificationPage> {
    const params = new HttpParams()
      .set('role', role)
      .set('userId', userId)
      .set('page', page)
      .set('size', size)
      .set('unread', unreadOnly);
    return this.http.get<NotificationPage>(
      `${API_BASE_URL}/notifications`,
      { params }
    );
  }

  unreadCount(role: string, userId: string): Observable<number> {
    const params = new HttpParams()
      .set('role', role)
      .set('userId', userId)
      .set('unread', true)
      .set('size', 1);
    return this.http.get<NotificationPage>(`${API_BASE_URL}/notifications`, { params }).pipe(
      map((page) => page.totalElements)
    );
  }

  markAsRead(id: string): Observable<Notification> {
    return this.http.patch<Notification>(`${API_BASE_URL}/notifications/${encodeURIComponent(id)}/lue`, {});
  }

  markAllAsRead(): Observable<{ updatedCount: number }> {
    return this.http.patch<{ updatedCount: number }>(`${API_BASE_URL}/notifications/lire-tout`, {});
  }

  delete(id: string): Observable<void> {
    return this.http.delete<void>(`${API_BASE_URL}/notifications/${encodeURIComponent(id)}`);
  }
}
