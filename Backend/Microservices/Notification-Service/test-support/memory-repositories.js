export function createMemoryRepositories() {
  const rows = new Map();
  const deliveryRows = new Map();
  let nextId = 1;
  let nextDeliveryId = 1;

  const notifications = {
    async create(input) {
      if (input.sourceEventId) {
        const duplicate = [...rows.values()]
          .find((row) => row.source_event_id === input.sourceEventId);
        if (duplicate) return duplicate;
      }
      const row = {
        id: String(nextId++),
        user_id: input.recipientId ?? input.userId ?? null,
        recipient_role: input.recipientRole ?? null,
        recipient_id: input.recipientId ?? input.userId ?? null,
        order_id: input.orderId ?? null,
        statut_commande: input.statutCommande ?? null,
        type: input.type,
        titre: input.titre,
        message: input.message,
        reference_id: input.orderId ?? input.referenceId ?? null,
        source_event_id: input.sourceEventId ?? null,
        date_creation: new Date(),
        created_at: new Date(),
        updated_at: new Date(),
        lu: 0,
        statut: 'NON_LUE'
      };
      rows.set(row.id, row);
      return row;
    },
    async upsertAdmin(input) {
      const existing = [...rows.values()].find((row) =>
        row.recipient_role === 'ADMIN' && row.order_id === input.orderId);
      if (existing) {
        Object.assign(existing, {
          type: input.type,
          titre: input.titre,
          message: input.message,
          statut_commande: input.statutCommande,
          updated_at: new Date()
        });
        return existing;
      }
      return this.create({
        ...input,
        recipientRole: 'ADMIN',
        sourceEventId: null
      });
    },
    async findById(id) {
      return rows.get(String(id)) ?? null;
    },
    async list({ role, userId, unread, page, size }) {
      const matching = [...rows.values()]
        .filter((row) => role === undefined || row.recipient_role === role)
        .filter((row) => userId === undefined
          || row.recipient_id === userId
          || (role === 'LIVREUR' && row.recipient_id === null))
        .filter((row) => !unread || !row.lu)
        .sort((left, right) => right.date_creation - left.date_creation);
      return {
        content: matching.slice(page * size, page * size + size),
        totalElements: matching.length,
        page,
        size
      };
    },
    async deleteByOrderId(orderId) {
      let deleted = 0;
      for (const [id, row] of rows) {
        if (String(row.order_id) === String(orderId)) {
          rows.delete(id);
          deleted++;
        }
      }
      return deleted;
    },
    async update(id, values) {
      const row = rows.get(String(id));
      Object.assign(row, {
        type: values.type,
        titre: values.titre,
        message: values.message,
        reference_id: values.referenceId ?? null
      });
      return row;
    },
    async markRead(id) {
      const row = rows.get(String(id));
      row.lu = 1;
      row.statut = 'LUE';
      return row;
    },
    async markAllRead(userId, role) {
      let updatedCount = 0;
      for (const row of rows.values()) {
        if (row.recipient_role === role
            && row.recipient_id === userId
            && !row.lu) {
          row.lu = 1;
          row.statut = 'LUE';
          updatedCount++;
        }
      }
      return updatedCount;
    },
    async delete(id) {
      return rows.delete(String(id));
    },
    async countUnread(userId, role) {
      return [...rows.values()].filter((row) =>
        row.recipient_role === role
        && (row.recipient_id === userId || (role === 'LIVREUR' && row.recipient_id === null))
        && !row.lu).length;
    }
  };

  const deliveries = {
    async create(notificationId, channel, recipient, status, executor, lastError) {
      const row = {
        id: String(nextDeliveryId++),
        notification_id: notificationId,
        channel,
        recipient,
        status,
        attempt_count: 0,
        last_error: lastError,
        created_at: new Date(),
        updated_at: new Date(),
        sent_at: null
      };
      deliveryRows.set(row.id, row);
      return row;
    },
    async history(notificationId) {
      return [...deliveryRows.values()]
        .filter((row) => row.notification_id === notificationId);
    }
  };

  const pool = {
    async getConnection() {
      return {
        beginTransaction: async () => {},
        commit: async () => {},
        rollback: async () => {},
        release: () => {}
      };
    }
  };

  return { pool, notifications, deliveries, rows, deliveryRows };
}
