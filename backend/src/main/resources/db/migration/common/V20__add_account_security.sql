ALTER TABLE app_users ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE app_users ADD COLUMN email_verified_at TIMESTAMP(6);
ALTER TABLE app_users ADD COLUMN admin_two_factor_enabled BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE app_users SET email_verified = TRUE, email_verified_at = updated_at;
UPDATE app_users SET admin_two_factor_enabled = TRUE WHERE role = 'ADMIN';

CREATE TABLE account_security_tokens (
    id BIGINT NOT NULL AUTO_INCREMENT,
    public_id VARCHAR(36) NOT NULL,
    user_id BIGINT NOT NULL,
    token_type VARCHAR(30) NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    expires_at TIMESTAMP(6) NOT NULL,
    consumed_at TIMESTAMP(6),
    failed_attempts INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_account_security_tokens_public UNIQUE (public_id),
    CONSTRAINT uq_account_security_tokens_hash UNIQUE (token_hash),
    CONSTRAINT fk_account_security_tokens_user
        FOREIGN KEY (user_id) REFERENCES app_users (id)
        ON DELETE CASCADE
);

CREATE INDEX idx_account_security_tokens_user_type
    ON account_security_tokens (user_id, token_type, created_at);
CREATE INDEX idx_account_security_tokens_expiry
    ON account_security_tokens (expires_at);

CREATE TABLE login_attempt_limits (
    identifier_hash VARCHAR(64) NOT NULL,
    failed_attempts INTEGER NOT NULL,
    first_failed_at TIMESTAMP(6) NOT NULL,
    blocked_until TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (identifier_hash)
);

CREATE INDEX idx_login_attempt_limits_blocked
    ON login_attempt_limits (blocked_until);
