ALTER TABLE notifications
  ADD COLUMN recipient_role VARCHAR(20) NULL,
  ADD COLUMN recipient_id VARCHAR(191) NULL,
  ADD COLUMN order_id BIGINT UNSIGNED NULL,
  ADD COLUMN statut_commande VARCHAR(30) NULL,
  ADD COLUMN created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  ADD COLUMN updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3);

UPDATE notifications
SET recipient_role = 'CLIENT',
    recipient_id = user_id,
    order_id = CASE
      WHEN reference_id REGEXP '^[0-9]+$' THEN CAST(reference_id AS UNSIGNED)
      ELSE NULL
    END,
    created_at = date_creation,
    updated_at = date_creation;

ALTER TABLE notifications
  ADD COLUMN admin_order_id BIGINT UNSIGNED
    GENERATED ALWAYS AS (CASE WHEN recipient_role = 'ADMIN' THEN order_id ELSE NULL END) STORED,
  ADD UNIQUE KEY uq_notifications_admin_order (admin_order_id),
  ADD KEY idx_notifications_recipient (recipient_role, recipient_id, created_at),
  ADD KEY idx_notifications_order (order_id, created_at);
