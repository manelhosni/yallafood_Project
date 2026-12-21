import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { from, switchMap } from 'rxjs';
import { API_BASE_URL } from './api.config';
import { AuthService } from './auth.service';

export const keycloakInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.url.startsWith(`${API_BASE_URL}/`)) {
    return next(request);
  }

  return from(inject(AuthService).getAccessToken()).pipe(
    switchMap((token) =>
      token
        ? next(request.clone({ setHeaders: { Authorization: `Bearer ${token}` } }))
        : next(request)
    )
  );
};
