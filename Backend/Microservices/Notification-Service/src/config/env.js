import dotenv from 'dotenv';
import { fileURLToPath } from 'node:url';

dotenv.config({ path: fileURLToPath(new URL('../../.env', import.meta.url)) });

function integer(name, fallback, minimum = 1) {
  const parsed = Number.parseInt(process.env[name] ?? String(fallback), 10);
  if (!Number.isInteger(parsed) || parsed < minimum) {
    throw new Error(`${name} must be an integer greater than or equal to ${minimum}.`);
  }
  return parsed;
}

function boolean(name, fallback = false) {
  const value = process.env[name];
  if (value === undefined) return fallback;
  return value.toLowerCase() === 'true';
}

const issuer = process.env.KEYCLOAK_ISSUER_URI ?? 'http://localhost:8089/realms/yallafood';

export const config = Object.freeze({
  nodeEnv: process.env.NODE_ENV ?? 'development',
  port: integer('PORT', 8088),
  database: Object.freeze({
    host: process.env.DB_HOST ?? 'localhost',
    port: integer('DB_PORT', 3306),
    user: process.env.DB_USER ?? 'root',
    password: process.env.DB_PASSWORD ?? '',
    bootstrapUser: process.env.DB_BOOTSTRAP_USER ?? process.env.DB_USER ?? 'root',
    bootstrapPassword: process.env.DB_BOOTSTRAP_PASSWORD
      ?? process.env.DB_PASSWORD
      ?? '',
    name: process.env.DB_NAME ?? 'notification_db',
    ssl: boolean('DB_SSL', false),
    sslCa: process.env.DB_SSL_CA ?? '',
    createDatabase: boolean('DB_CREATE_DATABASE', true)
  }),
  keycloak: Object.freeze({
    issuer,
    jwksUri: process.env.KEYCLOAK_JWKS_URI
      ?? `${issuer.replace(/\/$/, '')}/protocol/openid-connect/certs`
  }),
  restaurantServiceUrl: process.env.RESTAURANT_SERVICE_URL ?? 'http://localhost:8082',
  rabbitmq: Object.freeze({
    enabled: boolean('RABBITMQ_ENABLED', false),
    host: process.env.RABBITMQ_HOST ?? 'localhost',
    port: integer('RABBITMQ_PORT', 5672),
    username: process.env.RABBITMQ_USERNAME ?? 'guest',
    password: process.env.RABBITMQ_PASSWORD ?? 'guest',
    vhost: process.env.RABBITMQ_VHOST ?? '/',
    exchange: 'yallafood.events',
    queue: process.env.RABBITMQ_NOTIFICATION_QUEUE ?? 'notification.events',
    deadLetterExchange: 'yallafood.events.dead-letter',
    deadLetterQueue: 'notification.events.dead-letter',
    deadLetterRoutingKey: 'notification.events.dead-letter'
  }),
  eureka: Object.freeze({
    enabled: boolean('EUREKA_ENABLED', false),
    serverUrl: process.env.EUREKA_SERVER_URL ?? 'http://localhost:8761/eureka',
    app: 'NOTIFICATION-SERVICE',
    hostname: process.env.EUREKA_INSTANCE_HOSTNAME ?? 'localhost'
  }),
  smtp: Object.freeze({
    host: process.env.SMTP_HOST ?? '',
    port: integer('SMTP_PORT', 587),
    secure: boolean('SMTP_SECURE', false),
    username: process.env.SMTP_USERNAME ?? '',
    password: process.env.SMTP_PASSWORD ?? '',
    from: process.env.EMAIL_FROM ?? 'notifications@yallafood.local'
  }),
  delivery: Object.freeze({
    maxAttempts: integer('DELIVERY_MAX_ATTEMPTS', 3),
    retryBaseMs: integer('DELIVERY_RETRY_BASE_MS', 1000)
  })
});

export function validateConfig(settings = config) {
  if (!/^[A-Za-z0-9_]+$/.test(settings.database.name)) {
    throw new Error('DB_NAME may contain only letters, digits, and underscores.');
  }
  if (!settings.keycloak.issuer || !settings.keycloak.jwksUri) {
    throw new Error('Keycloak issuer and JWKS URLs are required.');
  }
  return settings;
}
