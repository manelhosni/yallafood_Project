export class DeliveryRepository {
  constructor(pool) {
    this.pool = pool;
  }

  async create(
    notificationId,
    channel,
    recipient,
    status = 'PENDING',
    executor = this.pool,
    lastError = null
  ) {
    const [result] = await executor.execute(
      `INSERT INTO notification_deliveries
        (notification_id, channel, recipient, status, next_attempt_at, last_error)
       VALUES (?, ?, ?, ?, CASE WHEN ? = 'PENDING' THEN CURRENT_TIMESTAMP(3) ELSE NULL END, ?)`,
      [notificationId, channel, recipient, status, status, lastError]
    );
    return this.findById(String(result.insertId), executor);
  }

  async claimDue(limit = 10) {
    const connection = await this.pool.getConnection();
    try {
      await connection.beginTransaction();
      const [rows] = await connection.query(
        `SELECT * FROM notification_deliveries
         WHERE status = 'PENDING'
           AND next_attempt_at <= CURRENT_TIMESTAMP(3)
         ORDER BY id
         LIMIT ?
         FOR UPDATE SKIP LOCKED`,
        [limit]
      );
      for (const row of rows) {
        await connection.execute(
          `UPDATE notification_deliveries
           SET status = 'SENDING', attempt_count = attempt_count + 1
           WHERE id = ?`,
          [row.id]
        );
        row.status = 'SENDING';
        row.attempt_count += 1;
      }
      await connection.commit();
      return rows;
    } catch (error) {
      await connection.rollback();
      throw error;
    } finally {
      connection.release();
    }
  }

  async markSent(id, providerMessageId) {
    await this.pool.execute(
      `UPDATE notification_deliveries
       SET status = 'SENT', provider_message_id = ?, last_error = NULL,
           sent_at = CURRENT_TIMESTAMP(3), next_attempt_at = NULL
       WHERE id = ?`,
      [providerMessageId ?? null, id]
    );
  }

  async markFailed(id, error, retryAt) {
    await this.pool.execute(
      `UPDATE notification_deliveries
       SET status = ?, last_error = ?, next_attempt_at = ?
       WHERE id = ?`,
      [
        retryAt ? 'PENDING' : 'FAILED',
        String(error).slice(0, 500),
        retryAt,
        id
      ]
    );
  }

  async history(notificationId) {
    const [rows] = await this.pool.execute(
      `SELECT id, notification_id, channel, recipient, status, attempt_count,
              provider_message_id, last_error, created_at, updated_at, sent_at
       FROM notification_deliveries
       WHERE notification_id = ?
       ORDER BY created_at DESC, id DESC`,
      [notificationId]
    );
    return rows;
  }

  async findById(id, executor = this.pool) {
    const [rows] = await executor.execute(
      'SELECT * FROM notification_deliveries WHERE id = ?',
      [id]
    );
    return rows[0] ?? null;
  }
}
