import test from 'node:test';
import assert from 'node:assert/strict';
import { initializeDatabase } from '../src/db/migrate.js';
import { NotificationRepository } from '../src/repositories/notification.repository.js';
import { DeliveryRepository } from '../src/repositories/delivery.repository.js';

test('creates the MySQL schema and persists notifications and delivery history', {
  skip: process.env.TEST_MYSQL !== '1'
}, async () => {
  const settings = {
    database: {
      host: process.env.DB_HOST ?? '127.0.0.1',
      port: Number(process.env.DB_PORT ?? 3306),
      user: process.env.DB_USER ?? 'root',
      password: process.env.DB_PASSWORD ?? '',
      bootstrapUser: process.env.DB_BOOTSTRAP_USER ?? process.env.DB_USER ?? 'root',
      bootstrapPassword: process.env.DB_BOOTSTRAP_PASSWORD ?? process.env.DB_PASSWORD ?? '',
      name: process.env.DB_NAME ?? 'notification_db',
      ssl: process.env.DB_SSL === 'true',
      sslCa: process.env.DB_SSL_CA ?? '',
      createDatabase: true
    }
  };
  const pool = await initializeDatabase(settings, { info() {} });
  try {
    const notifications = new NotificationRepository(pool);
    const deliveries = new DeliveryRepository(pool);
    const sourceEventId = `mysql-test-${Date.now()}`;
    const created = await notifications.create({
      recipientRole: 'CLIENT',
      recipientId: 'mysql-test-user',
      orderId: '42',
      statutCommande: 'ACCEPTEE',
      type: 'COMMANDE_ACCEPTEE',
      titre: 'Commande confirmée',
      message: 'Commande 42',
      sourceEventId
    });
    const duplicate = await notifications.create({
      recipientRole: 'CLIENT',
      recipientId: null,
      orderId: '42',
      statutCommande: 'ACCEPTEE',
      type: 'COMMANDE_ACCEPTEE',
      titre: 'Duplicate should not replace original',
      message: 'Duplicate',
      sourceEventId
    });

    assert.equal(String(duplicate.id), String(created.id));
    assert.equal(duplicate.user_id, 'mysql-test-user');
    const page = await notifications.list({
      role: 'CLIENT',
      userId: 'mysql-test-user',
      unread: true,
      page: 0,
      size: 10
    });
    assert.equal(page.totalElements, 1);
    assert.equal(await notifications.countUnread('mysql-test-user', 'CLIENT'), 1);

    await deliveries.create(created.id, 'EMAIL', 'test@example.test');
    assert.equal((await deliveries.history(created.id)).length, 1);
    await notifications.markRead(created.id);
    assert.equal(await notifications.countUnread('mysql-test-user', 'CLIENT'), 0);
    await notifications.delete(created.id);
  } finally {
    await pool.end();
  }
});
