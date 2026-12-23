ALTER TABLE notifications ADD COLUMN reply_to varchar(255) NULL;
COMMENT ON COLUMN notifications.reply_to IS 'Where an answer to an email should go, if not to its sender';
