import test from 'node:test';
import assert from 'node:assert/strict';
import { NotificationService } from '../src/services/notification.service.js';
import { createMemoryRepositories } from '../test-support/memory-repositories.js';

function fixture() {
  const repositories = createMemoryRepositories();
  const service = new NotificationService({
    ...repositories,
    restaurantResolver: {
      ownerIdForRestaurant: async () => '2',
      ownerIdsForActor: async (actor) => actor.email === 'rest@example.test' ? ['2'] : ['9']
    },
    emailProvider: { isConfigured: () => false },
    logger: { info() {} }
  });
  return { ...repositories, service };
}

const event = (status, eventId = status) => ({
  routingKey: status === 'EN_ATTENTE' ? 'commande.created' : 'commande.status.changed',
  orderId: '42',
  clientId: 'client-1',
  restaurantId: '3',
  statutCommande: status,
  message: `Votre commande est ${status.toLowerCase()}.`,
  eventId
});

test('routes lifecycle notifications by role and maintains one admin row per order', async () => {
  const { service, rows } = fixture();
  const created = await service.createFromEvent(event('EN_ATTENTE', 'created-42'));
  assert.deepEqual(created.map((item) => item.recipientRole), ['RESTAURATEUR', 'ADMIN']);
  assert.equal(created[0].recipientId, '2');
  assert.equal(created[1].statutCommande, 'EN_ATTENTE');

  const accepted = await service.createFromEvent(event('ACCEPTEE', 'accepted-42'));
  assert.equal(accepted[0].recipientRole, 'CLIENT');
  assert.equal(accepted[0].recipientId, 'client-1');
  assert.equal(accepted[0].type, 'COMMANDE_ACCEPTEE');
  assert.equal(accepted[1].id, created[1].id);
  assert.equal(accepted[1].statutCommande, 'ACCEPTEE');

  const delivered = await service.createFromEvent(event('LIVREE', 'delivered-42'));
  assert.equal(delivered[0].type, 'LIVREE');
  assert.equal(delivered[1].statutCommande, 'LIVREE');
  const admins = [...rows.values()].filter((row) => row.recipient_role === 'ADMIN');
  assert.equal(admins.length, 1);
});

test('PRETE routes to a shared driver inbox; cancellation informs client and restaurant', async () => {
  const { service } = fixture();
  const ready = await service.createFromEvent(event('PRETE'));
  assert.equal(ready[0].recipientRole, 'LIVREUR');
  assert.equal(ready[0].type, 'A_LIVRER');

  const cancelled = await service.createFromEvent(event('ANNULEE'));
  assert.deepEqual(cancelled.slice(0, 2).map((item) => item.recipientRole), ['CLIENT', 'RESTAURATEUR']);
  assert.equal(cancelled[2].recipientRole, 'ADMIN');
});

test('delivery lifecycle events target the courier and keep one admin order row', async () => {
  const { service, rows } = fixture();
  const event = (status) => ({
    routingKey: 'livraison.status.changed',
    orderId: '88',
    clientId: 'client-8',
    livreurId: 'courier-sub-8',
    livraisonStatus: status,
    eventId: `livraison-88-${status}`
  });

  const assigned = await service.createFromEvent(event('LIVREUR_ASSIGNE'));
  assert.equal(assigned[0].recipientRole, 'LIVREUR');
  assert.equal(assigned[0].recipientId, 'courier-sub-8');
  assert.equal(assigned.at(-1).statutCommande, 'EN_LIVRAISON');

  const enRoute = await service.createFromEvent(event('EN_LIVRAISON'));
  assert.deepEqual(enRoute.slice(0, 2).map((row) => row.recipientRole), ['CLIENT', 'LIVREUR']);
  const arrived = await service.createFromEvent(event('LIVREUR_ARRIVE'));
  assert.equal(arrived[0].recipientRole, 'CLIENT');
  const delivered = await service.createFromEvent(event('LIVREE'));
  assert.equal(delivered[0].type, 'LIVREE');
  assert.equal(delivered.at(-1).statutCommande, 'LIVREE');

  const adminRows = [...rows.values()].filter((row) =>
    row.recipient_role === 'ADMIN' && row.order_id === '88');
  assert.equal(adminRows.length, 1);
  assert.equal(adminRows[0].statut_commande, 'LIVREE');
});

test('duplicate lifecycle events and order deletion are idempotent', async () => {
  const { service, rows } = fixture();
  const first = await service.createFromEvent(event('EN_ATTENTE', 'same-event'));
  const duplicate = await service.createFromEvent(event('EN_ATTENTE', 'same-event'));
  assert.equal(first[0].id, duplicate[0].id);
  assert.equal(first[1].id, duplicate[1].id);
  await service.createFromEvent({ routingKey: 'commande.deleted', orderId: '42' });
  assert.equal(rows.size, 0);
});

test('recipient scope rejects other users and roles', async () => {
  const { service } = fixture();
  await service.createFromEvent(event('EN_PREPARATION'));
  const ownClient = { sub: 'client-1', roles: ['CLIENT'] };
  const otherClient = { sub: 'client-2', roles: ['CLIENT'] };
  const ownPage = await service.listForUser('CLIENT', 'client-1', ownClient, {
    page: 0, size: 10
  });
  assert.equal(ownPage.totalElements, 1);
  await assert.rejects(
    service.listForUser('CLIENT', 'client-2', ownClient, { page: 0, size: 10 }),
    { status: 403, code: 'FORBIDDEN' }
  );
  await assert.rejects(
    service.listForUser('ADMIN', null, otherClient, { page: 0, size: 10 }),
    { status: 403, code: 'FORBIDDEN' }
  );
});

test('restaurateur ownership is resolved from the authenticated account', async () => {
  const { service } = fixture();
  await service.createFromEvent(event('EN_ATTENTE'));
  const owner = {
    sub: 'rest-sub',
    email: 'rest@example.test',
    roles: ['RESTAURATEUR'],
    accessToken: 'owner-token'
  };
  const otherOwner = {
    ...owner,
    sub: 'other-sub',
    email: 'other@example.test',
    accessToken: 'other-token'
  };
  const owned = await service.listForUser('RESTAURATEUR', owner.sub, owner, {
    page: 0, size: 10
  });
  const other = await service.listForUser('RESTAURATEUR', otherOwner.sub, otherOwner, {
    page: 0, size: 10
  });

  assert.equal(owned.totalElements, 1);
  assert.equal(owned.content[0].recipientId, '2');
  assert.equal(other.totalElements, 0);
  await assert.rejects(
    service.listForUser('RESTAURATEUR', '2', owner, { page: 0, size: 10 }),
    { status: 403, code: 'FORBIDDEN' }
  );
});
