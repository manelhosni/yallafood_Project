export class DeliveryWorker {
  constructor({ deliveries, notifications, emailProvider, smsProvider, settings, logger = console }) {
    this.deliveries = deliveries;
    this.notifications = notifications;
    this.emailProvider = emailProvider;
    this.smsProvider = smsProvider;
    this.settings = settings;
    this.logger = logger;
    this.timer = null;
    this.running = false;
  }

  start(intervalMs = 5000) {
    if (this.timer) return;
    this.timer = setInterval(() => {
      void this.processPending().catch((error) => {
        this.logger.error('Delivery worker batch failed', { error: error.message });
      });
    }, intervalMs);
    this.timer.unref?.();
    void this.processPending().catch((error) => {
      this.logger.error('Initial delivery worker batch failed', { error: error.message });
    });
  }

  stop() {
    if (this.timer) clearInterval(this.timer);
    this.timer = null;
  }

  async processPending() {
    if (this.running) return;
    this.running = true;
    try {
      const batch = await this.deliveries.claimDue(10);
      for (const delivery of batch) {
        await this.sendOne(delivery);
      }
    } finally {
      this.running = false;
    }
  }

  async sendOne(delivery) {
    try {
      const notification = await this.notifications.findById(String(delivery.notification_id));
      if (!notification) {
        await this.deliveries.markFailed(delivery.id, 'NOTIFICATION_NOT_FOUND', null);
        return;
      }
      const provider = delivery.channel === 'EMAIL' ? this.emailProvider : this.smsProvider;
      if (!provider.isConfigured()) {
        await this.deliveries.markFailed(delivery.id, 'PROVIDER_NOT_CONFIGURED', null);
        return;
      }
      const result = delivery.channel === 'EMAIL'
        ? await provider.send({
            recipient: delivery.recipient,
            subject: notification.titre,
            text: notification.message
          })
        : await provider.send({
            recipient: delivery.recipient,
            message: notification.message
          });
      await this.deliveries.markSent(delivery.id, result?.messageId ?? null);
      this.logger.info('Notification delivery sent', {
        deliveryId: String(delivery.id),
        channel: delivery.channel,
        attempt: delivery.attempt_count
      });
    } catch (error) {
      const retryAt = delivery.attempt_count < this.settings.maxAttempts
        ? new Date(Date.now() + Math.min(
            this.settings.retryBaseMs * (2 ** (delivery.attempt_count - 1)),
            60_000
          ))
        : null;
      const errorCode = typeof error.code === 'string' ? error.code : 'DELIVERY_FAILED';
      await this.deliveries.markFailed(delivery.id, errorCode, retryAt);
      this.logger.warn('Notification delivery failed', {
        deliveryId: String(delivery.id),
        channel: delivery.channel,
        attempt: delivery.attempt_count,
        retryScheduled: Boolean(retryAt),
        errorCode
      });
    }
  }
}
