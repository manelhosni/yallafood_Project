import test from 'node:test';
import assert from 'node:assert/strict';
import request from 'supertest';
import {
  createLocalJWKSet,
  exportJWK,
  generateKeyPair,
  SignJWT
} from 'jose';
import { createApp } from '../src/app.js';
import { createJwtAuth } from '../src/middleware/jwt-auth.js';
import { NotificationService } from '../src/services/notification.service.js';
import { createMemoryRepositories } from '../test-support/memory-repositories.js';

const issuer = 'https://issuer.example.test/realms/yallafood';

async function fixture() {
  const { publicKey, privateKey } = await generateKeyPair('RS256');
  const jwks = createLocalJWKSet({ keys: [await exportJWK(publicKey)] });
  const repositories = createMemoryRepositories();
  const service = new NotificationService({
    ...repositories,
    restaurantResolver: {
      ownerIdForRestaurant: async () => '7',
      ownerIdsForActor: async (actor) => actor.email === 'owner@example.test' ? ['7'] : ['8']
    },
    emailProvider: { isConfigured: () => false },
    logger: { info() {} }
  });
  const app = createApp({
    service,
    pool: { query: async () => [[{ ok: 1 }]] },
    config: {
      port: 8088,
      keycloak: { issuer, jwksUri: 'https://issuer.example.test/jwks' },
      rabbitmq: { enabled: false }
    },
    authenticate: createJwtAuth({
      issuer,
      jwksUri: 'https://issuer.example.test/jwks',
      jwks
    }),
    logger: { error() {} }
  });

  async function token(subject, role, email = null) {
    const claims = { realm_access: { roles: [role] } };
    if (email) claims.email = email;
    return new SignJWT(claims)
      .setProtectedHeader({ alg: 'RS256' })
      .setIssuer(issuer)
      .setSubject(subject)
      .setExpirationTime('5m')
      .sign(privateKey);
  }

  return { app, token, service };
}

test('lists only role- and user-scoped notifications; manual creation is unavailable', async () => {
  const { app, token, service } = await fixture();
  await service.createFromEvent({
    routingKey: 'commande.status.changed',
    orderId: '42',
    clientId: 'client-1',
    restaurantId: '3',
    statutCommande: 'EN_PREPARATION',
    message: 'Commande en préparation'
  });

  const clientToken = await token('client-1', 'CLIENT');
  const otherClientToken = await token('client-2', 'CLIENT');
  await request(app).get('/notifications').expect(401);
  await request(app)
    .get('/notifications')
    .query({ role: 'CLIENT', userId: 'client-1' })
    .set('Authorization', `Bearer ${clientToken}`)
    .expect(200)
    .expect((response) => {
      assert.equal(response.body.totalElements, 1);
      assert.equal(response.body.content[0].recipientRole, 'CLIENT');
      assert.equal(response.body.content[0].orderId, '42');
    });

  await request(app)
    .get('/notifications')
    .query({ role: 'CLIENT', userId: 'client-2' })
    .set('Authorization', `Bearer ${clientToken}`)
    .expect(403);
  await request(app)
    .post('/notifications')
    .set('Authorization', `Bearer ${clientToken}`)
    .send({ type: 'LIVREE', message: 'Ne doit pas être créée manuellement.' })
    .expect(404);
  await request(app)
    .get('/notifications')
    .query({ role: 'CLIENT', userId: 'client-1' })
    .set('Authorization', `Bearer ${otherClientToken}`)
    .expect(403);
});

test('PATCH marks notifications read and DELETE removes the owned notification', async () => {
  const { app, token, service } = await fixture();
  const clientToken = await token('client-1', 'CLIENT');
  const notifications = await service.createFromEvent({
    routingKey: 'commande.status.changed',
    orderId: '42',
    clientId: 'client-1',
    restaurantId: '3',
    statutCommande: 'EN_PREPARATION',
    message: 'Commande en préparation'
  });

  await request(app)
    .patch(`/notifications/${notifications[0].id}/lue`)
    .set('Authorization', `Bearer ${clientToken}`)
    .expect(200)
    .expect((response) => assert.equal(response.body.lu, true));

  await request(app)
    .patch('/notifications/lire-tout')
    .set('Authorization', `Bearer ${clientToken}`)
    .expect(200)
    .expect({ updatedCount: 0 });

  await request(app)
    .delete(`/notifications/${notifications[0].id}`)
    .set('Authorization', `Bearer ${clientToken}`)
    .expect(204);
});

test('restaurateur notifications are scoped to the owner account, not the restaurant number', async () => {
  const { app, token, service } = await fixture();
  await service.createFromEvent({
    routingKey: 'commande.created',
    orderId: '42',
    clientId: 'client-1',
    restaurantId: '3',
    statutCommande: 'EN_ATTENTE',
    message: 'Nouvelle commande'
  });
  const ownerToken = await token('owner-sub', 'RESTAURATEUR', 'owner@example.test');
  const otherOwnerToken = await token('other-sub', 'RESTAURATEUR', 'other@example.test');

  await request(app)
    .get('/notifications')
    .query({ role: 'RESTAURATEUR', userId: 'owner-sub' })
    .set('Authorization', `Bearer ${ownerToken}`)
    .expect(200)
    .expect((response) => {
      assert.equal(response.body.totalElements, 1);
      assert.equal(response.body.content[0].recipientId, '7');
    });
  const notificationId = (await service.listForUser(
    'RESTAURATEUR',
    'owner-sub',
    { sub: 'owner-sub', email: 'owner@example.test', roles: ['RESTAURATEUR'] },
    { page: 0, size: 10 }
  )).content[0].id;

  await request(app)
    .get('/notifications')
    .query({ role: 'RESTAURATEUR', userId: 'owner-sub' })
    .set('Authorization', `Bearer ${otherOwnerToken}`)
    .expect(403);
  await request(app)
    .patch(`/notifications/${notificationId}/lue`)
    .set('Authorization', `Bearer ${otherOwnerToken}`)
    .expect(403);
  await request(app)
    .delete(`/notifications/${notificationId}`)
    .set('Authorization', `Bearer ${otherOwnerToken}`)
    .expect(403);

  await request(app)
    .get('/notifications')
    .query({ role: 'RESTAURATEUR', userId: 'other-sub' })
    .set('Authorization', `Bearer ${otherOwnerToken}`)
    .expect(200)
    .expect((response) => assert.equal(response.body.totalElements, 0));
});

test('driver listing requires its authenticated user ID', async () => {
  const { app, token, service } = await fixture();
  await service.createFromEvent({
    routingKey: 'commande.status.changed',
    orderId: '42',
    clientId: 'client-1',
    restaurantId: '3',
    statutCommande: 'PRETE',
    message: 'Commande prête'
  });
  const otherDriverNotification = await service.notifications.create({
    recipientRole: 'LIVREUR',
    recipientId: 'driver-2',
    orderId: '91',
    statutCommande: 'PRETE',
    type: 'A_LIVRER',
    titre: 'Commande prête',
    message: 'Commande attribuée à un autre livreur'
  });
  const driverToken = await token('driver-1', 'LIVREUR');

  await request(app)
    .get('/notifications')
    .query({ role: 'LIVREUR' })
    .set('Authorization', `Bearer ${driverToken}`)
    .expect(403);

  await request(app)
    .get('/notifications')
    .query({ role: 'LIVREUR', userId: 'driver-1' })
    .set('Authorization', `Bearer ${driverToken}`)
    .expect(200)
    .expect((response) => assert.equal(response.body.totalElements, 1));
  const sharedId = (await service.listForUser(
    'LIVREUR',
    'driver-1',
    { sub: 'driver-1', roles: ['LIVREUR'] },
    { page: 0, size: 10 }
  )).content[0].id;
  await request(app)
    .patch(`/notifications/${sharedId}/lue`)
    .set('Authorization', `Bearer ${driverToken}`)
    .expect(403);
  await request(app)
    .delete(`/notifications/${sharedId}`)
    .set('Authorization', `Bearer ${driverToken}`)
    .expect(403);
  await request(app)
    .patch('/notifications/lire-tout')
    .set('Authorization', `Bearer ${driverToken}`)
    .expect(200)
    .expect({ updatedCount: 0 });
  await request(app)
    .patch(`/notifications/${otherDriverNotification.id}/lue`)
    .set('Authorization', `Bearer ${driverToken}`)
    .expect(403);
  await request(app)
    .delete(`/notifications/${otherDriverNotification.id}`)
    .set('Authorization', `Bearer ${driverToken}`)
    .expect(403);
});

test('admin can list tracking notifications only and cannot mutate them', async () => {
  const { app, token, service } = await fixture();
  await service.createFromEvent({
    routingKey: 'commande.status.changed',
    orderId: '42',
    clientId: 'client-1',
    restaurantId: '3',
    statutCommande: 'EN_PREPARATION',
    message: 'Commande en préparation'
  });
  const adminToken = await token('admin-1', 'ADMIN');
  await request(app)
    .get('/notifications')
    .query({ role: 'ADMIN' })
    .set('Authorization', `Bearer ${adminToken}`)
    .expect(200)
    .expect((response) => assert.equal(response.body.totalElements, 1));
  await request(app)
    .get('/notifications')
    .query({ role: 'CLIENT', userId: 'client-1' })
    .set('Authorization', `Bearer ${adminToken}`)
    .expect(403);
  await request(app)
    .patch('/notifications/1/lue')
    .set('Authorization', `Bearer ${adminToken}`)
    .expect(403);
  await request(app)
    .delete('/notifications/2')
    .set('Authorization', `Bearer ${adminToken}`)
    .expect(403);
});

test('users cannot read, mark, or delete another account notifications', async () => {
  const { app, token, service } = await fixture();
  const notifications = await service.createFromEvent({
    routingKey: 'commande.status.changed',
    orderId: '42',
    clientId: 'client-1',
    restaurantId: '3',
    statutCommande: 'EN_PREPARATION',
    message: 'Commande en préparation'
  });
  const otherClientToken = await token('client-2', 'CLIENT');

  await request(app)
    .get('/notifications')
    .query({ role: 'CLIENT', userId: 'client-1' })
    .set('Authorization', `Bearer ${otherClientToken}`)
    .expect(403);
  await request(app)
    .patch(`/notifications/${notifications[0].id}/lue`)
    .set('Authorization', `Bearer ${otherClientToken}`)
    .expect(403);
  await request(app)
    .delete(`/notifications/${notifications[0].id}`)
    .set('Authorization', `Bearer ${otherClientToken}`)
    .expect(403);
});

test('health endpoint remains public and rejects invalid list filters', async () => {
  const { app, token } = await fixture();
  const accessToken = await token('client-1', 'CLIENT');
  await request(app).get('/actuator/health').expect(200).expect((response) => {
    assert.equal(response.body.status, 'UP');
  });
  await request(app)
    .get('/notifications')
    .query({ role: 'SUPERUSER', userId: 'client-1' })
    .set('Authorization', `Bearer ${accessToken}`)
    .expect(400)
    .expect((response) => assert.equal(response.body.code, 'VALIDATION_ERROR'));
});
