ALTER TABLE app_users ALTER COLUMN email DROP NOT NULL;
ALTER TABLE app_users ADD COLUMN parental_consent_version VARCHAR(20);
CREATE INDEX idx_app_users_guardian_email ON app_users (guardian_email);
