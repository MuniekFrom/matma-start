CREATE INDEX idx_app_users_verification_cleanup
    ON app_users (email_verified, created_at);

CREATE INDEX idx_account_security_tokens_consumed
    ON account_security_tokens (consumed_at);

CREATE INDEX idx_login_attempt_limits_updated
    ON login_attempt_limits (updated_at);
