import test from 'node:test';
import assert from 'node:assert/strict';
import { parsePublishedEvent, RabbitConsumer } from '../src/messaging/rabbit.consumer.js';

test('parses command lifecycle fields used for notification routing', () => {
  const created = parsePublishedEvent(
    'commande.created',
    Buffer.from('Nouvelle commande reçue, COMMANDE_STATUT=EN_ATTENTE, commandeId=42, clientId=client-1, restaurantId=3'),
    { messageId: 'commande-42-EN_ATTENTE' }
  );
  assert.equal(created.orderId, '42');
  assert.equal(created.clientId, 'client-1');
  assert.equal(created.restaurantId, '3');
  assert.equal(created.statutCommande, 'EN_ATTENTE');
  assert.equal(created.eventId, 'commande-42-EN_ATTENTE');

  const accepted = parsePublishedEvent(
    'commande.validated',
    Buffer.from('COMMANDE_STATUT=ACCEPTEE, commandeId=42, clientId=client-1, restaurantId=3')
  );
  assert.equal(accepted.statutCommande, 'ACCEPTEE');
});

test('recognizes order deletions and ignores unrelated events', () => {
  const deleted = parsePublishedEvent(
    'commande.deleted',
    Buffer.from('commandeId=42'),
    { messageId: 'commande-42-DELETED' }
  );
  assert.equal(deleted.orderId, '42');
  assert.equal(parsePublishedEvent('livraison.requested', Buffer.from('commandeId=42')), null);
  assert.equal(parsePublishedEvent('commande.cancelled', Buffer.from('cancelled')), null);
});

test('parses delivery lifecycle events with the existing exchange routing contract', () => {
  const event = parsePublishedEvent(
    'livraison.status.changed',
    Buffer.from(JSON.stringify({
      orderId: 42,
      clientId: 'client-sub',
      livreurId: 'courier-sub',
      statut: 'LIVREUR_ARRIVE'
    })),
    { messageId: 'livraison-42-arrive' }
  );
  assert.deepEqual(event, {
    routingKey: 'livraison.status.changed',
    orderId: '42',
    clientId: 'client-sub',
    livreurId: 'courier-sub',
    livraisonStatus: 'LIVREUR_ARRIVE',
    message: null,
    eventId: 'livraison-42-arrive'
  });
});

test('consumer passes delivery events to Notification-Service and acknowledges them', async () => {
  const consumed = [];
  const acknowledgements = [];
  const rejected = [];
  const consumer = new RabbitConsumer({
    settings: { enabled: true },
    notificationService: { createFromEvent: async (event) => consumed.push(event) },
    logger: { debug() {}, error() {} }
  });
  consumer.channel = {
    ack: (message) => acknowledgements.push(message),
    nack: (message) => rejected.push(message)
  };
  const message = {
    fields: { routingKey: 'livraison.status.changed' },
    properties: { messageId: 'livraison-42-en-route', headers: {} },
    content: Buffer.from(JSON.stringify({
      orderId: 42,
      clientId: 'client-sub',
      livreurId: 'courier-sub',
      statut: 'EN_LIVRAISON'
    }))
  };

  await consumer.handleMessage(message);

  assert.equal(consumed.length, 1);
  assert.equal(consumed[0].livraisonStatus, 'EN_LIVRAISON');
  assert.deepEqual(acknowledgements, [message]);
  assert.deepEqual(rejected, []);
});

test('rejects malformed or oversized supported events', () => {
  assert.throws(
    () => parsePublishedEvent('commande.validated', Buffer.from('  ')),
    { name: 'InvalidEventError' }
  );
  assert.throws(
    () => parsePublishedEvent('commande.created', Buffer.from('COMMANDE_STATUT=EN_ATTENTE, commandeId=1')),
    { name: 'InvalidEventError' }
  );
  assert.throws(
    () => parsePublishedEvent('commande.validated', Buffer.alloc(2001, 'a')),
    { name: 'InvalidEventError' }
  );
  assert.throws(
    () => parsePublishedEvent(
      'livraison.status.changed',
      Buffer.from('{"orderId":42,"clientId":"client-sub","statut":"INCONNU"}'),
      { messageId: 'livraison-42-livree' }
    ),
    { name: 'InvalidEventError' }
  );
  assert.throws(
    () => parsePublishedEvent(
      'livraison.status.changed',
      Buffer.from('{"orderId":42,"clientId":"client-sub","statut":"LIVREE"}')
    ),
    { name: 'InvalidEventError' }
  );
});
