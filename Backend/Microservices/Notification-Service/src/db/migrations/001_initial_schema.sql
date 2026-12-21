CREATE TABLE notifications (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id VARCHAR(191) NULL,
  type VARCHAR(50) NOT NULL,
  titre VARCHAR(150) NOT NULL,
  message VARCHAR(2000) NOT NULL,
  reference_id VARCHAR(100) NULL,
  source_event_id VARCHAR(200) NULL,
  date_creation DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  lu BOOLEAN NOT NULL DEFAULT FALSE,
  statut VARCHAR(20) NOT NULL DEFAULT 'NON_LUE',
  PRIMARY KEY (id),
  UNIQUE KEY uq_notifications_source_event (source_event_id),
  KEY idx_notifications_user_date (user_id, date_creation),
  KEY idx_notifications_user_read (user_id, lu, date_creation)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE notification_deliveries (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  notification_id BIGINT UNSIGNED NOT NULL,
  channel ENUM('EMAIL', 'SMS') NOT NULL,
  recipient VARCHAR(320) NOT NULL,
  status ENUM('PENDING', 'SENDING', 'SENT', 'FAILED', 'SKIPPED') NOT NULL DEFAULT 'PENDING',
  attempt_count INT UNSIGNED NOT NULL DEFAULT 0,
  next_attempt_at DATETIME(3) NULL,
  provider_message_id VARCHAR(191) NULL,
  last_error VARCHAR(500) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  sent_at DATETIME(3) NULL,
  PRIMARY KEY (id),
  KEY idx_notification_deliveries_pending (status, next_attempt_at, id),
  KEY idx_notification_deliveries_notification (notification_id, created_at),
  CONSTRAINT fk_notification_deliveries_notification
    FOREIGN KEY (notification_id) REFERENCES notifications (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
