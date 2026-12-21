import amqp from 'amqplib';
import { InvalidEventError } from '../errors/app-error.js';

const COMMAND_ID_PATTERN = /(?:^|[\s,])commandeId=([0-9]+)(?:[\s,]|$)/;
const CLIENT_ID_PATTERN = /(?:^|[\s,])clientId=([^,\s]+)(?:[\s,]|$)/;
const STATUS_PATTERN = /(?:^|[\s,])COMMANDE_STATUT=([A-Z_]+)(?:[\s,]|$)/;
const DELIVERY_STATUSES = new Set([
  'LIVREUR_ASSIGNE',
  'EN_LIVRAISON',
  'LIVREUR_ARRIVE',
  'LIVREE'
]);
const RETRY_QUEUES = [
  { name: 'notification.events.retry.1', ttl: 1000 },
  { name: 'notification.events.retry.2', ttl: 5000 }
];

export function parsePublishedEvent(routingKey, content, properties = {}) {
  if (![
    'commande.created',
    'commande.status.changed',
    'commande.validated',
    'commande.deleted',
    'livraison.status.changed'
  ].includes(routingKey)) {
    return null;
  }
  const message = content.toString('utf8').trim();
  if (!message || message.length > 2000) {
    throw new InvalidEventError('Event body is empty or too large.');
  }

  const match = COMMAND_ID_PATTERN.exec(message);
  const eventId = properties.messageId ?? properties.headers?.eventId ?? null;
  if (eventId !== null && (typeof eventId !== 'string' || eventId.length > 200)) {
    throw new InvalidEventError('Event identifier is invalid.');
  }

  if (routingKey === 'livraison.status.changed') {
    let payload;
    try {
      payload = JSON.parse(message);
    } catch {
      throw new InvalidEventError('Delivery lifecycle event must be valid JSON.');
    }
    if (!payload || Array.isArray(payload) || typeof payload !== 'object') {
      throw new InvalidEventError('Delivery lifecycle event must be a JSON object.');
    }
    const orderId = typeof payload.orderId === 'number' && Number.isSafeInteger(payload.orderId)
      ? String(payload.orderId)
      : payload.orderId;
    if (typeof orderId !== 'string' || !/^[1-9]\d{0,19}$/.test(orderId)
        || typeof payload.clientId !== 'string' || !payload.clientId.trim()
        || payload.clientId.length > 191
        || !DELIVERY_STATUSES.has(payload.statut)) {
      throw new InvalidEventError('Delivery lifecycle event has an invalid order, client, or status.');
    }
    if (payload.livreurId !== undefined
        && (typeof payload.livreurId !== 'string'
          || !payload.livreurId.trim()
          || payload.livreurId.length > 191)) {
      throw new InvalidEventError('Delivery lifecycle event has an invalid courier subject.');
    }
    if (payload.statut === 'LIVREUR_ASSIGNE' && !payload.livreurId) {
      throw new InvalidEventError('LIVREUR_ASSIGNE requires the courier Keycloak subject.');
    }
    if (!eventId) {
      throw new InvalidEventError('Delivery lifecycle event requires an AMQP messageId.');
    }
    return {
      routingKey,
      orderId,
      clientId: payload.clientId,
      livreurId: payload.livreurId ?? null,
      livraisonStatus: payload.statut,
      message: typeof payload.message === 'string' && payload.message.trim()
        ? payload.message.trim()
        : null,
      eventId
    };
  }

  if (routingKey === 'commande.deleted') {
    if (!match) throw new InvalidEventError('The deletion event has no order identifier.');
    return { routingKey, orderId: match[1], eventId };
  }

  if (routingKey.startsWith('commande.')) {
    const clientId = CLIENT_ID_PATTERN.exec(message)?.[1];
    const restaurantId = /(?:^|[\s,])restaurantId=([0-9]+)(?:[\s,]|$)/.exec(message)?.[1];
    const status = STATUS_PATTERN.exec(message)?.[1]
      ?? (routingKey === 'commande.validated' ? 'ACCEPTEE' : null);
    if (!clientId || !restaurantId || !status || !match) {
      throw new InvalidEventError('The command event is missing its order, status, or recipient.');
    }
    return {
      routingKey,
      orderId: match[1],
      clientId,
      restaurantId,
      statutCommande: status,
      message: `Votre commande est ${status.toLowerCase().replaceAll('_', ' ')}.`,
      eventId
    };
  }

  return null;
}

export class RabbitConsumer {
  constructor({ settings, notificationService, logger = console, connect = amqp.connect }) {
    this.settings = settings;
    this.notificationService = notificationService;
    this.logger = logger;
    this.connect = connect;
    this.connection = null;
    this.channel = null;
    this.running = false;
    this.state = settings.enabled ? 'STARTING' : 'DISABLED';
  }

  status() {
    return this.state;
  }

  async start() {
    if (!this.settings.enabled || this.running) return;
    this.running = true;
    void this.connectionLoop();
  }

  async stop() {
    this.running = false;
    this.state = 'STOPPED';
    await this.channel?.close().catch(() => {});
    await this.connection?.close().catch(() => {});
    this.channel = null;
    this.connection = null;
  }

  async connectionLoop() {
    let retryDelay = 1000;
    while (this.running) {
      try {
        const url = new URL(`amqp://${encodeURIComponent(this.settings.username)}:${
          encodeURIComponent(this.settings.password)
        }@${this.settings.host}:${this.settings.port}`);
        url.pathname = encodeURIComponent(this.settings.vhost);
        this.connection = await this.connect(url.toString());
        this.connection.on('error', (error) => {
          this.logger.warn('RabbitMQ connection error', { errorName: error.name });
        });
        this.connection.on('close', () => {
          if (this.running) this.state = 'RECONNECTING';
        });
        this.channel = await this.connection.createConfirmChannel();
        await this.configureTopology();
        await this.channel.prefetch(1);
        await this.channel.consume(
          this.settings.queue,
          (message) => {
            if (message) void this.handleMessage(message);
          },
          { noAck: false }
        );
        this.state = 'UP';
        retryDelay = 1000;
        this.logger.info('RabbitMQ consumer started', {
          queue: this.settings.queue,
          exchange: this.settings.exchange
        });
        await new Promise((resolve) => this.connection.once('close', resolve));
      } catch (error) {
        this.state = 'RECONNECTING';
        this.logger.warn('RabbitMQ consumer unavailable; retry scheduled', {
          retryDelay,
          errorName: error.name
        });
      } finally {
        await this.channel?.close().catch(() => {});
        await this.connection?.close().catch(() => {});
        this.channel = null;
        this.connection = null;
      }

      if (this.running) {
        await new Promise((resolve) => setTimeout(resolve, retryDelay));
        retryDelay = Math.min(retryDelay * 2, 30_000);
      }
    }
  }

  async configureTopology() {
    const channel = this.channel;
    await channel.assertExchange(this.settings.exchange, 'topic', { durable: true });
    await channel.assertQueue(this.settings.queue, { durable: true });
    await channel.bindQueue(this.settings.queue, this.settings.exchange, '#');

    await channel.assertExchange(this.settings.deadLetterExchange, 'topic', { durable: true });
    await channel.assertQueue(this.settings.deadLetterQueue, { durable: true });
    await channel.bindQueue(
      this.settings.deadLetterQueue,
      this.settings.deadLetterExchange,
      this.settings.deadLetterRoutingKey
    );

    for (const retry of RETRY_QUEUES) {
      await channel.assertQueue(retry.name, {
        durable: true,
        arguments: {
          'x-message-ttl': retry.ttl,
          'x-dead-letter-exchange': this.settings.exchange
        }
      });
    }
  }

  async handleMessage(message) {
    const routingKey = message.fields.routingKey;
    try {
      const event = parsePublishedEvent(routingKey, message.content, message.properties);
      if (!event) {
        this.logger.debug('Ignoring unsupported RabbitMQ routing key', { routingKey });
        this.channel.ack(message);
        return;
      }
      await this.notificationService.createFromEvent(event);
      this.channel.ack(message);
    } catch (error) {
      const attempt = Number(message.properties.headers?.['x-notification-attempt'] ?? 0);
      this.logger.error('RabbitMQ notification event failed', {
        routingKey,
        attempt,
        errorName: error.name
      });
      await this.retryOrDeadLetter(message, attempt);
    }
  }

  async retryOrDeadLetter(message, attempt) {
    const headers = { ...message.properties.headers };
    const properties = {
      persistent: true,
      contentType: message.properties.contentType,
      messageId: message.properties.messageId,
      headers
    };

    try {
      if (attempt < RETRY_QUEUES.length) {
        headers['x-notification-attempt'] = attempt + 1;
        await this.publishConfirmed(
          (channel, callback) => channel.sendToQueue(
            RETRY_QUEUES[attempt].name,
            message.content,
            properties,
            callback
          )
        );
      } else {
        await this.publishConfirmed(
          (channel, callback) => channel.publish(
            this.settings.deadLetterExchange,
            this.settings.deadLetterRoutingKey,
            message.content,
            properties,
            callback
          )
        );
      }
      this.channel.ack(message);
    } catch (error) {
      this.logger.error('RabbitMQ retry/dead-letter publish failed', {
        routingKey: message.fields.routingKey,
        errorName: error.name
      });
      this.channel.nack(message, false, true);
    }
  }

  publishConfirmed(publish) {
    return new Promise((resolve, reject) => {
      publish(this.channel, (error) => error ? reject(error) : resolve());
    });
  }
}
