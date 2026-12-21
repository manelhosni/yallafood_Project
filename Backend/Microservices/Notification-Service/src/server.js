import { createServer } from 'node:http';
import { config, validateConfig } from './config/env.js';
import { initializeDatabase } from './db/migrate.js';
import { NotificationRepository } from './repositories/notification.repository.js';
import { DeliveryRepository } from './repositories/delivery.repository.js';
import { NotificationService } from './services/notification.service.js';
import { RestaurantResolver } from './integrations/restaurant-resolver.js';
import { EmailProvider } from './services/email.provider.js';
import { SmsProvider } from './services/sms.provider.js';
import { DeliveryWorker } from './services/delivery.worker.js';
import { RabbitConsumer } from './messaging/rabbit.consumer.js';
import { startEurekaRegistration } from './integrations/eureka.js';
import { createApp } from './app.js';

const logger = console;
const settings = validateConfig(config);
const pool = await initializeDatabase(settings, logger);
const notifications = new NotificationRepository(pool);
const deliveries = new DeliveryRepository(pool);
const emailProvider = new EmailProvider(settings.smtp);
const smsProvider = new SmsProvider();
const restaurantResolver = new RestaurantResolver({
  baseUrl: settings.restaurantServiceUrl
});
const service = new NotificationService({
  pool,
  notifications,
  deliveries,
  emailProvider,
  restaurantResolver,
  logger
});
const deliveryWorker = new DeliveryWorker({
  deliveries,
  notifications,
  emailProvider,
  smsProvider,
  settings: settings.delivery,
  logger
});
const rabbit = new RabbitConsumer({
  settings: settings.rabbitmq,
  notificationService: service,
  logger
});
const app = createApp({
  service,
  pool,
  config: settings,
  logger,
  rabbitStatus: () => rabbit.status()
});
const server = createServer(app);

await new Promise((resolve, reject) => {
  server.once('error', reject);
  server.listen(settings.port, resolve);
});

deliveryWorker.start();
await rabbit.start();
const eureka = startEurekaRegistration({
  settings: settings.eureka,
  port: settings.port,
  logger
});
logger.info(`NOTIFICATION-SERVICE listening on port ${settings.port}.`);

let closing = false;
async function shutdown(signal) {
  if (closing) return;
  closing = true;
  logger.info('Shutting down Notification-Service', { signal });
  deliveryWorker.stop();
  await rabbit.stop();
  await eureka.stop();
  await new Promise((resolve) => server.close(resolve));
  await pool.end();
}

process.once('SIGINT', () => void shutdown('SIGINT').then(() => process.exit(0)));
process.once('SIGTERM', () => void shutdown('SIGTERM').then(() => process.exit(0)));
