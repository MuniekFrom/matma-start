DELETE FROM account_security_tokens WHERE token_type = 'PARENTAL_CONSENT';

UPDATE app_users
SET requires_parental_consent = FALSE,
    guardian_email = NULL,
    parental_consent_status = 'NOT_REQUIRED',
    parental_consent_at = NULL;

