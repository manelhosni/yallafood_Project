import test from 'node:test';
import assert from 'node:assert/strict';
import { DeliveryWorker } from '../src/services/delivery.worker.js';

test('sends email using the configured provider and records success', async () => {
  const sent = [];
  const result = [];
  const worker = new DeliveryWorker({
    deliveries: {
      claimDue: async () => [{
        id: '1',
        notification_id: '10',
        channel: 'EMAIL',
        recipient: 'client@example.test',
        attempt_count: 1
      }],
      markSent: async (id, messageId) => result.push({ id, messageId }),
      markFailed: async () => assert.fail('Unexpected delivery failure')
    },
    notifications: {
      findById: async () => ({ titre: 'Commande confirmée', message: 'Commande 42' })
    },
    emailProvider: {
      isConfigured: () => true,
      send: async (message) => {
        sent.push(message);
        return { messageId: 'provider-1' };
      }
    },
    smsProvider: { isConfigured: () => false },
    settings: { maxAttempts: 3, retryBaseMs: 100 },
    logger: { info() {}, warn() {} }
  });

  await worker.processPending();
  assert.deepEqual(sent, [{
    recipient: 'client@example.test',
    subject: 'Commande confirmée',
    text: 'Commande 42'
  }]);
  assert.deepEqual(result, [{ id: '1', messageId: 'provider-1' }]);
});

test('schedules a bounded retry and never exposes provider error details', async () => {
  const failed = [];
  const worker = new DeliveryWorker({
    deliveries: {
      claimDue: async () => [{
        id: '2',
        notification_id: '11',
        channel: 'EMAIL',
        recipient: 'client@example.test',
        attempt_count: 1
      }],
      markSent: async () => assert.fail('Unexpected success'),
      markFailed: async (...args) => failed.push(args)
    },
    notifications: { findById: async () => ({ titre: 'Title', message: 'Message' }) },
    emailProvider: {
      isConfigured: () => true,
      send: async () => {
        const error = new Error('SMTP password must not be stored');
        error.code = 'ECONNECTION';
        throw error;
      }
    },
    smsProvider: { isConfigured: () => false },
    settings: { maxAttempts: 3, retryBaseMs: 100 },
    logger: { info() {}, warn() {} }
  });

  await worker.processPending();
  assert.equal(failed[0][0], '2');
  assert.equal(failed[0][1], 'ECONNECTION');
  assert.ok(failed[0][2] instanceof Date);
});
