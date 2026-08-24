ALTER TABLE app_users MODIFY COLUMN email VARCHAR(254) NULL;
ALTER TABLE app_users ADD COLUMN parental_consent_version VARCHAR(20);
CREATE INDEX idx_app_users_guardian_email ON app_users (guardian_email);
