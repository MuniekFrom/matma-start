ALTER TABLE app_users ADD COLUMN requires_parental_consent BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE app_users ADD COLUMN guardian_email VARCHAR(254);
ALTER TABLE app_users ADD COLUMN parental_consent_status VARCHAR(20) NOT NULL DEFAULT 'NOT_REQUIRED';
ALTER TABLE app_users ADD COLUMN parental_consent_at TIMESTAMP(6);
ALTER TABLE app_users ADD COLUMN terms_accepted_at TIMESTAMP(6);
ALTER TABLE app_users ADD COLUMN privacy_notice_acknowledged_at TIMESTAMP(6);
ALTER TABLE app_users ADD COLUMN terms_version VARCHAR(20);
ALTER TABLE app_users ADD COLUMN privacy_notice_version VARCHAR(20);
ALTER TABLE app_users ADD COLUMN public_profile_enabled BOOLEAN NOT NULL DEFAULT FALSE;

