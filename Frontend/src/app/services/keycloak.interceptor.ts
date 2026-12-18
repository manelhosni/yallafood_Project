import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { from, switchMap } from 'rxjs';
import { AuthService } from './auth.service';

const API_ORIGIN = 'http://localhost:8087';

export const keycloakInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.url.startsWith(`${API_ORIGIN}/`)) {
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
