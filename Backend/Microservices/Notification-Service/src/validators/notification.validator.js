import { ValidationError } from '../errors/app-error.js';

function optionalText(value, field, maxLength) {
  if (value === undefined || value === null) return null;
  if (typeof value !== 'string' || value.length > maxLength) {
    throw new ValidationError(`${field} doit être une chaîne de ${maxLength} caractères maximum.`);
  }
  const trimmed = value.trim();
  return trimmed || null;
}

export function validateListFilters(query) {
  const role = optionalText(query.role, 'role', 20);
  const userId = optionalText(query.userId, 'userId', 191);
  const unread = query.unread === 'true';
  if (role && !['CLIENT', 'RESTAURATEUR', 'LIVREUR', 'ADMIN'].includes(role)) {
    throw new ValidationError('role n’est pas reconnu.');
  }
  return { role: role ?? undefined, userId: userId ?? undefined, unread };
}

export function validatePage(query) {
  const page = query.page === undefined ? 0 : Number(query.page);
  const size = query.size === undefined ? 20 : Number(query.size);
  if (!Number.isInteger(page) || page < 0) {
    throw new ValidationError('page doit être un entier positif ou nul.');
  }
  if (!Number.isInteger(size) || size < 1 || size > 100) {
    throw new ValidationError('size doit être compris entre 1 et 100.');
  }
  return { page, size };
}

export function validateId(id) {
  if (!/^[1-9]\d{0,19}$/.test(id)) {
    throw new ValidationError('Identifiant invalide.');
  }
  return id;
}
