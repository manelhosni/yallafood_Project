import { Router } from 'express';
import {
  validateId,
  validateListFilters,
  validatePage
} from '../validators/notification.validator.js';
import { ForbiddenError } from '../errors/app-error.js';

const ALLOWED_ROLES = new Set(['CLIENT', 'RESTAURATEUR', 'LIVREUR', 'ADMIN']);

function requireNotificationRole(req, res, next) {
  if (!req.auth.roles.some((role) => ALLOWED_ROLES.has(role))) {
    return next(new ForbiddenError('Le rôle Keycloak ne permet pas de gérer les notifications.'));
  }
  return next();
}

export function createNotificationRouter({ service, authenticate }) {
  const router = Router();
  router.use(authenticate, requireNotificationRole);

  router.get('/test', (req, res) => {
    res.json({ service: 'NOTIFICATION-SERVICE', status: 'UP' });
  });

  router.get('/', async (req, res) => {
    const filters = validateListFilters(req.query);
    res.json(await service.listForUser(filters.role, filters.userId, req.auth, {
      ...validatePage(req.query),
      unread: filters.unread
    }));
  });

  router.patch('/lire-tout', async (req, res) => {
    res.json({ updatedCount: await service.markAllRead(req.auth) });
  });

  router.patch('/:id/lue', async (req, res) => {
    res.json(await service.markRead(validateId(req.params.id), req.auth));
  });

  router.delete('/:id', async (req, res) => {
    await service.delete(validateId(req.params.id), req.auth);
    res.status(204).end();
  });

  return router;
}
