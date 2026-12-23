-- Messages are written in the transaction that causes them and sent afterwards by a background job.
CREATE TABLE notifications (
  id              bigint       NOT NULL AUTO_INCREMENT,
  channel         varchar(10)  NOT NULL,
  recipient       varchar(255) NOT NULL,
  subject         varchar(255) NULL COMMENT 'Email only',
  body            text         NULL COMMENT 'Erased after delivery if sensitive',
  is_sensitive    bit(1)       NOT NULL,
  status          varchar(10)  NOT NULL,
  attempts        int          NOT NULL,
  next_attempt_at datetime(6)  NOT NULL COMMENT 'UTC',
  expires_at      datetime(6)  NULL COMMENT 'UTC; useless to send later than this',
  last_error      varchar(500) NULL,
  created_at      datetime(6)  NOT NULL COMMENT 'UTC',
  sent_at         datetime(6)  NULL COMMENT 'UTC',
  PRIMARY KEY (id),
  KEY ix_notifications_due (status, next_attempt_at),
  CONSTRAINT ck_notifications_status CHECK (status IN ('PENDING', 'SENT', 'FAILED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
