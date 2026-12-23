-- Tokens are stored as SHA-256 hashes from now on. Hashing the existing ones keeps everybody signed in.
UPDATE refresh_tokens SET token = SHA2(token, 256);
UPDATE password_reset_tokens SET token = SHA2(token, 256);

ALTER TABLE refresh_tokens ADD COLUMN rotated_at datetime(6) NULL COMMENT 'UTC; set when exchanged for a new token';
ALTER TABLE patients ADD COLUMN phone_code_attempts int NOT NULL DEFAULT 0;
ALTER TABLE doctors ADD COLUMN admin bit(1) NOT NULL DEFAULT 0;

-- Codes used to be stored as plain text; outstanding ones become invalid and can be requested again.
UPDATE patients SET phone_verification_code = NULL, phone_verification_code_expiry = NULL;

CREATE TABLE audit_log (
  id          bigint       NOT NULL AUTO_INCREMENT,
  occurred_at datetime(6)  NOT NULL COMMENT 'UTC',
  action      varchar(40)  NOT NULL,
  actor_role  varchar(20)  NULL COMMENT 'NULL if nobody was signed in',
  actor_id    bigint       NULL,
  ip_address  varchar(45)  NULL,
  detail      varchar(255) NULL,
  PRIMARY KEY (id),
  KEY ix_audit_log_actor (actor_role, actor_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
