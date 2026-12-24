-- The columns keep their names, so that the previous version keeps working while this one is being deployed.
COMMENT ON COLUMN patients.phone_verification_code IS 'bcrypt hash of the code sent to the email address';
COMMENT ON COLUMN patients.phone_verified IS 'Accounts from when codes were sent by SMS; new ones use email_verified';
COMMENT ON COLUMN patients.verification_token IS 'Unused';
