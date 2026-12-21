import test from 'node:test';
import assert from 'node:assert/strict';
import { startEurekaRegistration } from '../src/integrations/eureka.js';

test('registers the Node service under the existing Eureka application ID and deregisters cleanly', async () => {
  const calls = [];
  const registration = startEurekaRegistration({
    settings: {
      enabled: true,
      serverUrl: 'http://eureka.test:8761/eureka/',
      app: 'NOTIFICATION-SERVICE',
      hostname: 'notification.test',
      ipAddress: '192.0.2.10'
    },
    port: 8088,
    fetchImpl: async (url, options) => {
      calls.push({ url, options });
      return new Response(null, { status: 204 });
    },
    logger: { info() {}, warn() {} }
  });

  await registration.ready;
  assert.equal(registration.status(), 'UP');
  assert.equal(calls[0].url, 'http://eureka.test:8761/eureka/apps/NOTIFICATION-SERVICE');
  assert.equal(calls[0].options.method, 'POST');
  const body = JSON.parse(calls[0].options.body);
  assert.equal(body.instance.app, 'NOTIFICATION-SERVICE');
  assert.equal(body.instance.ipAddr, '192.0.2.10');
  assert.equal(body.instance.port.$, 8088);
  assert.equal(body.instance.healthCheckUrl, 'http://notification.test:8088/actuator/health');

  await registration.stop();
  assert.equal(calls[1].options.method, 'DELETE');
  assert.equal(registration.status(), 'STOPPED');
});
