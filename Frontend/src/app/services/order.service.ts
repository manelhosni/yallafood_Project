import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { CommandeRequest, CommandeResponse, CommandeStatus } from '../models/yalla.models';
import { API_BASE_URL } from './api.config';

@Injectable({ providedIn: 'root' })
export class OrderService {
  private readonly http = inject(HttpClient);

  create(request: CommandeRequest, idempotencyKey: string): Observable<CommandeResponse> {
    return this.http.post<CommandeResponse>(`${API_BASE_URL}/commandes`, request, {
      headers: { 'Idempotency-Key': idempotencyKey },
    });
  }

  listForClient(clientId: string): Observable<CommandeResponse[]> {
    return this.http.get<CommandeResponse[]>(
      `${API_BASE_URL}/commandes/client/${encodeURIComponent(clientId)}`
    );
  }

  listForRestaurateur(): Observable<CommandeResponse[]> {
    return this.http.get<CommandeResponse[]>(`${API_BASE_URL}/commandes/restaurateur`);
  }

  listAll(): Observable<CommandeResponse[]> {
    return this.http.get<CommandeResponse[]>(`${API_BASE_URL}/commandes`);
  }

  getById(id: number): Observable<CommandeResponse> {
    return this.http.get<CommandeResponse>(`${API_BASE_URL}/commandes/${id}`);
  }

  update(id: number, request: CommandeRequest): Observable<CommandeResponse> {
    return this.http.put<CommandeResponse>(`${API_BASE_URL}/commandes/${id}`, request);
  }

  updateStatus(id: number, statut: CommandeStatus): Observable<CommandeResponse> {
    return this.http.put<CommandeResponse>(`${API_BASE_URL}/commandes/${id}/statut`, { statut });
  }

}
