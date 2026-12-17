import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { UserRole } from '../models/yalla.models';

export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  if (auth.isLoggedIn()) {
    return true;
  }
  return inject(Router).createUrlTree(['/login'], {
    queryParams: { returnUrl: state.url },
  });
};

export const roleGuard: CanActivateFn = (route) => {
  const requiredRoles = route.data['roles'] as UserRole[] | undefined;
  if (!requiredRoles) {
    return true;
  }
  const user = inject(AuthService).user();
  return user && requiredRoles.includes(user.role)
    ? true
    : inject(Router).createUrlTree(['/']);
};
