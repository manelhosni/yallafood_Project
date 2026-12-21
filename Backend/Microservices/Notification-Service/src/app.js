import express from 'express';
import { createJwtAuth } from './middleware/jwt-auth.js';
import { createErrorHandler } from './middleware/error-handler.js';
import { createNotificationRouter } from './routes/notification.routes.js';

const openApiDocument = {
  openapi: '3.0.3',
  info: {
    title: 'YallaFood Notification Service',
    version: '1.0.0'
  },
  paths: {
    '/notifications': {
      get: { summary: 'List notifications filtered by recipient role and user' }
    },
    '/notifications/lire-tout': {
      patch: { summary: 'Mark all current-user notifications as read' }
    },
    '/notifications/{id}': {
      delete: { summary: 'Delete a notification' }
    },
    '/notifications/{id}/lue': { patch: { summary: 'Mark a notification as read' } }
  }
};

export function createApp({ service, pool, config, authenticate, logger = console, rabbitStatus }) {
  const app = express();
  const auth = authenticate ?? createJwtAuth(config.keycloak);

  app.disable('x-powered-by');
  app.use(express.json({ limit: '64kb' }));

  const health = async (req, res) => {
    let database = 'UP';
    try {
      await pool.query('SELECT 1');
    } catch {
      database = 'DOWN';
    }
    const status = database === 'UP' ? 'UP' : 'DOWN';
    res.status(status === 'UP' ? 200 : 503).json({
      status,
      components: {
        db: { status: database },
        rabbit: { status: rabbitStatus?.() ?? (config.rabbitmq.enabled ? 'STARTING' : 'DISABLED') }
      }
    });
  };

  app.get('/', (req, res) => {
    res.json({ service: 'NOTIFICATION-SERVICE', port: config.port, status: 'UP' });
  });
  app.get('/health', health);
  app.get('/actuator/health', health);
  app.get('/v3/api-docs', (req, res) => res.json(openApiDocument));
  app.use('/notifications', createNotificationRouter({ service, authenticate: auth }));
  app.use(createErrorHandler(logger));
  return app;
}
