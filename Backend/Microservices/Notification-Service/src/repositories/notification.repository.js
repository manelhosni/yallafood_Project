export class NotificationRepository {
  constructor(pool) {
    this.pool = pool;
  }

  async create(notification, executor = this.pool) {
    const [result] = await executor.execute(
      `INSERT INTO notifications
        (user_id, type, titre, message, reference_id, source_event_id,
         recipient_role, recipient_id, order_id, statut_commande)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
       ON DUPLICATE KEY UPDATE id = LAST_INSERT_ID(id)`,
      [
        notification.recipientId ?? notification.userId ?? null,
        notification.type,
        notification.titre,
        notification.message,
        notification.orderId ?? notification.referenceId ?? null,
        notification.sourceEventId ?? null,
        notification.recipientRole ?? null,
        notification.recipientId ?? notification.userId ?? null,
        notification.orderId ?? null,
        notification.statutCommande ?? null
      ]
    );
    return this.findById(String(result.insertId), executor);
  }

  async upsertAdmin(notification, executor = this.pool) {
    const [result] = await executor.execute(
      `INSERT INTO notifications
        (type, titre, message, reference_id, recipient_role, order_id, statut_commande)
       VALUES (?, ?, ?, ?, 'ADMIN', ?, ?)
       ON DUPLICATE KEY UPDATE
         id = LAST_INSERT_ID(id),
         type = VALUES(type),
         titre = VALUES(titre),
         message = VALUES(message),
         reference_id = VALUES(reference_id),
         statut_commande = VALUES(statut_commande),
         updated_at = CURRENT_TIMESTAMP(3)`,
      [
        notification.type,
        notification.titre,
        notification.message,
        String(notification.orderId),
        notification.orderId,
        notification.statutCommande
      ]
    );
    return this.findById(String(result.insertId), executor);
  }

  async findById(id, executor = this.pool) {
    const [rows] = await executor.execute(
      'SELECT * FROM notifications WHERE id = ?',
      [id]
    );
    return rows[0] ?? null;
  }

  async list({ role, userId, unread, page, size }, executor = this.pool) {
    const filters = [];
    const values = [];
    if (role !== undefined) {
      filters.push('recipient_role = ?');
      values.push(role);
    }
    if (userId !== undefined) {
      filters.push("(recipient_id = ? OR (recipient_role = 'LIVREUR' AND recipient_id IS NULL))");
      values.push(userId);
    }
    if (unread === true) filters.push('lu = FALSE');

    const where = filters.length ? `WHERE ${filters.join(' AND ')}` : '';
    const [countRows] = await executor.execute(
      `SELECT COUNT(*) AS total FROM notifications ${where}`,
      values
    );
    const offset = page * size;
    const [rows] = await executor.execute(
      `SELECT * FROM notifications ${where}
       ORDER BY date_creation DESC, id DESC
       LIMIT ? OFFSET ?`,
      [...values, size, offset]
    );
    return { content: rows, totalElements: Number(countRows[0].total), page, size };
  }

  async deleteByOrderId(orderId, executor = this.pool) {
    const [result] = await executor.execute('DELETE FROM notifications WHERE order_id = ?', [orderId]);
    return result.affectedRows;
  }

  async update(id, values, executor = this.pool) {
    await executor.execute(
      `UPDATE notifications
       SET type = ?, titre = ?, message = ?, reference_id = ?
       WHERE id = ?`,
      [values.type, values.titre, values.message, values.referenceId ?? null, id]
    );
    return this.findById(id, executor);
  }

  async markRead(id, executor = this.pool) {
    await executor.execute(
      "UPDATE notifications SET lu = TRUE, statut = 'LUE' WHERE id = ?",
      [id]
    );
    return this.findById(id, executor);
  }

  async markAllRead(userId, role) {
    const [result] = await this.pool.execute(
      "UPDATE notifications SET lu = TRUE, statut = 'LUE' WHERE recipient_role = ? AND recipient_id = ? AND lu = FALSE",
      [role, userId]
    );
    return result.affectedRows;
  }

  async delete(id, executor = this.pool) {
    const [result] = await executor.execute('DELETE FROM notifications WHERE id = ?', [id]);
    return result.affectedRows > 0;
  }

  async countUnread(userId, role) {
    const [rows] = await this.pool.execute(
      "SELECT COUNT(*) AS total FROM notifications WHERE recipient_role = ? AND (recipient_id = ? OR (recipient_role = 'LIVREUR' AND recipient_id IS NULL)) AND lu = FALSE",
      [role, userId]
    );
    return Number(rows[0].total);
  }
}
