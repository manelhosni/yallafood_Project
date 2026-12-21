import { ServiceUnavailableError } from '../errors/app-error.js';

export class RestaurantResolver {
  constructor({ baseUrl, fetchImpl = fetch }) {
    this.baseUrl = baseUrl.replace(/\/$/, '');
    this.fetch = fetchImpl;
  }

  async ownerIdForRestaurant(restaurantId) {
    const restaurant = await this.request(`/restaurants/${encodeURIComponent(restaurantId)}`);
    if (!Number.isInteger(restaurant.idRestaurateur)) {
      throw new ServiceUnavailableError(
        'Restaurant-Service n’a pas fourni l’identifiant du restaurateur propriétaire.'
      );
    }
    return String(restaurant.idRestaurateur);
  }

  async ownerIdsForActor(actor) {
    if (!actor.accessToken) {
      throw new ServiceUnavailableError('Le jeton utilisateur est requis pour vérifier ses restaurants.');
    }
    const restaurants = await this.request('/restaurants/mine', actor.accessToken);
    if (!Array.isArray(restaurants)) {
      throw new ServiceUnavailableError('Restaurant-Service a renvoyé une liste de restaurants invalide.');
    }
    return [...new Set(restaurants
      .map((restaurant) => restaurant.idRestaurateur)
      .filter(Number.isInteger)
      .map(String))];
  }

  async request(path, accessToken) {
    let response;
    try {
      response = await this.fetch(`${this.baseUrl}${path}`, {
        headers: accessToken ? { Authorization: `Bearer ${accessToken}` } : {}
      });
    } catch {
      throw new ServiceUnavailableError('Restaurant-Service est injoignable.');
    }
    if (!response.ok) {
      throw new ServiceUnavailableError(
        `Restaurant-Service a répondu avec le statut HTTP ${response.status}.`
      );
    }
    try {
      return await response.json();
    } catch {
      throw new ServiceUnavailableError('Restaurant-Service a renvoyé une réponse JSON invalide.');
    }
  }
}
