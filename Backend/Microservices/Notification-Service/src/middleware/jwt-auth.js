import { createRemoteJWKSet, jwtVerify } from 'jose';
import { UnauthorizedError } from '../errors/app-error.js';

export function createJwtAuth({ issuer, jwksUri, jwks }) {
  const keySet = jwks ?? createRemoteJWKSet(new URL(jwksUri));
  return async function authenticate(req, res, next) {
    const header = req.get('authorization');
    if (!header?.startsWith('Bearer ')) {
      return next(new UnauthorizedError());
    }

    try {
      const { payload } = await jwtVerify(header.slice(7), keySet, { issuer });
      if (typeof payload.sub !== 'string' || payload.sub.length === 0) {
        throw new Error('JWT subject is missing.');
      }
      const realmRoles = payload.realm_access?.roles;
      req.auth = {
        sub: payload.sub,
        roles: Array.isArray(realmRoles)
          ? realmRoles.filter((role) => typeof role === 'string')
          : [],
        email: typeof payload.email === 'string' ? payload.email : null,
        accessToken: header.slice(7)
      };
      return next();
    } catch {
      return next(new UnauthorizedError('Jeton invalide ou expiré.'));
    }
  };
}
