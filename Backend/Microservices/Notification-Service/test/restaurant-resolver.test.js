import test from 'node:test';
import assert from 'node:assert/strict';
import { RestaurantResolver } from '../src/integrations/restaurant-resolver.js';

test('resolves restaurant account IDs and only the authenticated restaurateur-owned IDs', async () => {
  const calls = [];
  const resolver = new RestaurantResolver({
    baseUrl: 'http://restaurant-service:8082/',
    fetchImpl: async (url, options) => {
      calls.push({ url, options });
      return {
        ok: true,
        json: async () => url.endsWith('/restaurants/3')
          ? { idRestaurateur: 7 }
          : [{ idRestaurateur: 7 }, { idRestaurateur: 7 }]
      };
    }
  });

  assert.equal(await resolver.ownerIdForRestaurant('3'), '7');
  assert.deepEqual(await resolver.ownerIdsForActor({
    accessToken: 'signed-user-token'
  }), ['7']);
  assert.deepEqual(calls, [
    { url: 'http://restaurant-service:8082/restaurants/3', options: { headers: {} } },
    {
      url: 'http://restaurant-service:8082/restaurants/mine',
      options: { headers: { Authorization: 'Bearer signed-user-token' } }
    }
  ]);
});
