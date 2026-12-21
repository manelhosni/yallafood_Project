import { ForbiddenError, NotFoundError, ValidationError } from '../errors/app-error.js';

const DEFAULT_TITLES = Object.freeze({
  NOUVELLE_COMMANDE: 'Nouvelle commande à traiter',
  COMMANDE_ACCEPTEE: 'Commande acceptée',
  EN_PREPARATION: 'Commande en préparation',
  A_LIVRER: 'Commande prête à récupérer',
  LIVREUR_ASSIGNE: 'Livraison assignée',
  EN_LIVRAISON: 'Le livreur est en route',
  LIVREUR_ARRIVE: 'Le livreur est arrivé',
  LIVREE: 'Commande livrée',
  ANNULEE: 'Commande annulée',
  SUIVI_ADMIN: 'Suivi de commande'
});

function toIso(value) {
  return value instanceof Date ? value.toISOString() : new Date(value).toISOString();
}

export function toNotificationResponse(row) {
  const createdAt = toIso(row.created_at ?? row.date_creation);
  return {
    id: String(row.id),
    recipientRole: row.recipient_role,
    recipientId: row.recipient_id ?? row.user_id,
    orderId: row.order_id === null ? null : row.order_id === undefined ? row.reference_id : String(row.order_id),
    type: row.type,
    titre: row.titre,
    message: row.message,
    statutCommande: row.statut_commande,
    lu: Boolean(row.lu),
    statut: row.statut,
    createdAt,
    updatedAt: toIso(row.updated_at ?? row.date_creation),
    userId: row.recipient_id ?? row.user_id,
    referenceId: row.order_id === null ? row.reference_id : String(row.order_id ?? row.reference_id),
    dateCreation: createdAt,
    status: 'ACCEPTED',
    receivedAt: createdAt
  };
}

const ROLE_TYPES = new Set(['CLIENT', 'RESTAURATEUR', 'LIVREUR', 'ADMIN']);

function isAdmin(actor) {
  return actor.roles.includes('ADMIN');
}

function actorId(actor) {
  return actor.sub;
}

function actorRole(actor) {
  return ['ADMIN', 'RESTAURATEUR', 'LIVREUR', 'CLIENT']
    .find((role) => actor.roles.includes(role));
}

async function requireOwner(row, actor, restaurantResolver, allowSharedDriverRead = false) {
  if (isAdmin(actor)) {
    throw new ForbiddenError('Les notifications de suivi sont consultables, mais non modifiables.');
  }
  if (!actor.roles.includes(row.recipient_role)
      && !(row.recipient_role === 'LIVREUR' && row.recipient_id === null)) {
    throw new ForbiddenError('Vous n’êtes pas autorisé à accéder à cette notification.');
  }
  if (row.recipient_role === 'LIVREUR' && row.recipient_id === null) {
    if (!allowSharedDriverRead) {
      throw new ForbiddenError('Cette notification partagée n’est pas attribuée à votre compte.');
    }
    return;
  }
  if (row.recipient_role === 'RESTAURATEUR') {
    const ownerIds = await restaurantResolver.ownerIdsForActor(actor);
    if (!ownerIds.includes(String(row.recipient_id))) {
      throw new ForbiddenError('Vous n’êtes pas autorisé à accéder à cette notification.');
    }
    return;
  }
  if (row.recipient_id !== actorId(actor)) {
    throw new ForbiddenError('Vous n’êtes pas autorisé à accéder à cette notification.');
  }
}

export class NotificationService {
  constructor({ pool, notifications, deliveries, emailProvider, restaurantResolver, logger = console }) {
    this.pool = pool;
    this.notifications = notifications;
    this.deliveries = deliveries;
    this.emailProvider = emailProvider;
    this.restaurantResolver = restaurantResolver;
    this.logger = logger;
  }

  async create(request, actor) {
    const userId = this.resolveRecipient(request.userId, actor);
    const titre = request.titre ?? DEFAULT_TITLES[request.type]
      ?? request.type.replaceAll('_', ' ').toLowerCase();
    const connection = await this.pool.getConnection();
    let row;
    try {
      await connection.beginTransaction();
      row = await this.notifications.create({
        ...request,
        userId,
        titre,
        sourceEventId: null
      }, connection);
      if (actor.email) {
        const configured = this.emailProvider.isConfigured();
        await this.deliveries.create(
          row.id,
          'EMAIL',
          actor.email,
          configured ? 'PENDING' : 'SKIPPED',
          connection,
          configured ? null : 'SMTP_NOT_CONFIGURED'
        );
      }
      await connection.commit();
    } catch (error) {
      await connection.rollback();
      throw error;
    } finally {
      connection.release();
    }

    return toNotificationResponse(row);
  }

  async createFromEvent(event) {
    if (event.routingKey === 'livraison.status.changed') {
      return this.createFromDeliveryEvent(event);
    }
    if (event.routingKey === 'commande.deleted') {
      if (!event.orderId) throw new ValidationError('L’événement de suppression ne contient pas de commande.');
      await this.notifications.deleteByOrderId(event.orderId);
      return null;
    }
    if (!event.orderId || !event.statutCommande || !event.clientId || !event.restaurantId) {
      throw new ValidationError('L’événement ne contient pas les données requises.');
    }
    const status = event.statutCommande;
    const orderId = String(event.orderId);
    const restaurantOwnerId = ['EN_ATTENTE', 'ANNULEE'].includes(status)
      ? await this.restaurantResolver.ownerIdForRestaurant(event.restaurantId)
      : null;
    const message = `Commande #${orderId} — ${event.message}`;
    const notifications = [];
    const add = (recipientRole, recipientId, type, titre) => {
      notifications.push({ recipientRole, recipientId, type, titre });
    };

    if (status === 'EN_ATTENTE') {
      add('RESTAURATEUR', restaurantOwnerId, 'NOUVELLE_COMMANDE', DEFAULT_TITLES.NOUVELLE_COMMANDE);
    } else if (status === 'ACCEPTEE') {
      add('CLIENT', event.clientId, 'COMMANDE_ACCEPTEE', DEFAULT_TITLES.COMMANDE_ACCEPTEE);
    } else if (status === 'EN_PREPARATION') {
      add('CLIENT', event.clientId, 'EN_PREPARATION', DEFAULT_TITLES.EN_PREPARATION);
    } else if (status === 'PRETE') {
      add('LIVREUR', null, 'A_LIVRER', DEFAULT_TITLES.A_LIVRER);
    } else if (status === 'EN_LIVRAISON') {
      add('CLIENT', event.clientId, 'LIVREUR_ARRIVE', DEFAULT_TITLES.LIVREUR_ARRIVE);
    } else if (status === 'LIVREE') {
      add('CLIENT', event.clientId, 'LIVREE', DEFAULT_TITLES.LIVREE);
    } else if (status === 'ANNULEE') {
      add('CLIENT', event.clientId, 'ANNULEE', DEFAULT_TITLES.ANNULEE);
      add('RESTAURATEUR', restaurantOwnerId, 'ANNULEE', DEFAULT_TITLES.ANNULEE);
    }

    const results = [];
    for (const recipient of notifications) {
      const row = await this.notifications.create({
        ...recipient,
        orderId,
        statutCommande: status,
        message,
        sourceEventId: event.eventId
          ? `${event.eventId}:${recipient.recipientRole}:${recipient.recipientId ?? 'all'}`
          : null
      });
      results.push(toNotificationResponse(row));
    }
    const adminRow = await this.notifications.upsertAdmin({
      orderId,
      statutCommande: status,
      type: 'SUIVI_ADMIN',
      titre: DEFAULT_TITLES.SUIVI_ADMIN,
      message: `Commande #${orderId} : ${status}.`
    });
    this.logger.info('Rabbit event stored', {
      routingKey: event.routingKey,
      orderId,
      statutCommande: status,
      eventId: event.eventId ?? null
    });
    return [ ...results, toNotificationResponse(adminRow) ];
  }

  async createFromDeliveryEvent(event) {
    const status = event.livraisonStatus;
    const orderId = String(event.orderId);
    const orderStatus = status === 'LIVREE' ? 'LIVREE' : 'EN_LIVRAISON';
    const message = event.message ?? `Commande #${orderId} — ${DEFAULT_TITLES[status]}.`;
    const notifications = [];
    if (status !== 'LIVREUR_ASSIGNE') {
      notifications.push({
        recipientRole: 'CLIENT',
        recipientId: event.clientId,
        type: status,
        titre: DEFAULT_TITLES[status]
      });
    }
    if (event.livreurId) {
      notifications.push({
        recipientRole: 'LIVREUR',
        recipientId: event.livreurId,
        type: status,
        titre: DEFAULT_TITLES[status]
      });
    }

    const results = [];
    for (const recipient of notifications) {
      const row = await this.notifications.create({
        ...recipient,
        orderId,
        statutCommande: orderStatus,
        message,
        sourceEventId: `${event.eventId}:${recipient.recipientRole}:${recipient.recipientId}`
      });
      results.push(toNotificationResponse(row));
    }
    const adminRow = await this.notifications.upsertAdmin({
      orderId,
      statutCommande: orderStatus,
      type: 'SUIVI_ADMIN',
      titre: DEFAULT_TITLES.SUIVI_ADMIN,
      message: `Commande #${orderId} : ${orderStatus} (${status}).`
    });
    this.logger.info('Rabbit delivery event stored', {
      routingKey: event.routingKey,
      orderId,
      livraisonStatus: status,
      eventId: event.eventId
    });
    return [ ...results, toNotificationResponse(adminRow) ];
  }

  async list(actor, { page, size, unread = false }) {
    const role = actorRole(actor);
    return this.listForUser(role, isAdmin(actor) ? undefined : actorId(actor), actor, {
      page,
      size,
      unread
    });
  }

  async listForUser(role, userId, actor, { page, size, unread = false }) {
    this.authorizeUserScope(role, userId, actor);
    const recipientIds = role === 'RESTAURATEUR'
      ? await this.restaurantResolver.ownerIdsForActor(actor)
      : [userId];
    const result = recipientIds.length === 0
      ? { content: [], totalElements: 0 }
      : await this.notifications.list({
        role,
        userId: recipientIds[0],
        unread,
        page,
        size
      });
    return {
      content: result.content.map(toNotificationResponse),
      totalElements: result.totalElements,
      totalPages: Math.ceil(result.totalElements / size),
      size,
      number: page,
      numberOfElements: result.content.length,
      first: page === 0,
      last: page + 1 >= Math.ceil(result.totalElements / size),
      empty: result.content.length === 0
    };
  }

  async get(id, actor) {
    const row = await this.notifications.findById(id);
    if (!row) throw new NotFoundError();
    await requireOwner(row, actor, this.restaurantResolver, true);
    return toNotificationResponse(row);
  }

  async update(id, request, actor) {
    const row = await this.notifications.findById(id);
    if (!row) throw new NotFoundError();
    await requireOwner(row, actor, this.restaurantResolver);
    const updated = await this.notifications.update(id, {
      ...request,
      titre: request.titre ?? DEFAULT_TITLES[request.type]
        ?? request.type.replaceAll('_', ' ').toLowerCase()
    });
    return toNotificationResponse(updated);
  }

  async markRead(id, actor) {
    const row = await this.notifications.findById(id);
    if (!row) throw new NotFoundError();
    await requireOwner(row, actor, this.restaurantResolver);
    return toNotificationResponse(await this.notifications.markRead(id));
  }

  async markAllRead(actor) {
    const role = actorRole(actor);
    this.authorizeUserScope(role, actorId(actor), actor);
    if (role === 'RESTAURATEUR') {
      const ownerIds = await this.restaurantResolver.ownerIdsForActor(actor);
      let updated = 0;
      for (const ownerId of ownerIds) {
        updated += await this.notifications.markAllRead(ownerId, role);
      }
      return updated;
    }
    return this.notifications.markAllRead(actorId(actor), role);
  }

  async delete(id, actor) {
    const row = await this.notifications.findById(id);
    if (!row) throw new NotFoundError();
    await requireOwner(row, actor, this.restaurantResolver);
    await this.notifications.delete(id);
  }

  async unreadCount(userId, actor) {
    const role = actorRole(actor);
    this.authorizeUserScope(role, userId, actor);
    if (role === 'RESTAURATEUR') {
      const ownerIds = await this.restaurantResolver.ownerIdsForActor(actor);
      let total = 0;
      for (const ownerId of ownerIds) {
        total += await this.notifications.countUnread(ownerId, role);
      }
      return total;
    }
    return this.notifications.countUnread(userId, role);
  }

  async deliveryHistory(notificationId, actor) {
    const row = await this.notifications.findById(notificationId);
    if (!row) throw new NotFoundError();
    await requireOwner(row, actor, this.restaurantResolver);
    const history = await this.deliveries.history(notificationId);
    return history.map((delivery) => ({
      id: String(delivery.id),
      notificationId: String(delivery.notification_id),
      channel: delivery.channel,
      recipient: maskRecipient(delivery.recipient),
      status: delivery.status,
      attemptCount: delivery.attempt_count,
      providerMessageId: delivery.provider_message_id,
      error: delivery.last_error,
      createdAt: toIso(delivery.created_at),
      updatedAt: toIso(delivery.updated_at),
      sentAt: delivery.sent_at ? toIso(delivery.sent_at) : null
    }));
  }

  resolveRecipient(requestedUserId, actor) {
    if (isAdmin(actor)) return requestedUserId ?? actor.sub;
    if (requestedUserId && requestedUserId !== actor.sub) {
      throw new ForbiddenError('Vous ne pouvez créer que vos propres notifications.');
    }
    return actor.sub;
  }

  authorizeUserScope(role, userId, actor) {
    if (role && !ROLE_TYPES.has(role)) {
      throw new ValidationError('Le rôle demandé est invalide.');
    }
    if (isAdmin(actor)) {
      if (role !== 'ADMIN') {
        throw new ForbiddenError('Un administrateur peut consulter uniquement les notifications de suivi.');
      }
      return;
    }
    if (!role
        || !actor.roles.includes(role)
        || !userId
        || userId !== actorId(actor)) {
      throw new ForbiddenError('Vous ne pouvez consulter que vos propres notifications.');
    }
  }
}

function maskRecipient(recipient) {
  const [name, domain] = String(recipient).split('@');
  if (!domain) return '***';
  return `${name.slice(0, 1)}***@${domain}`;
}
