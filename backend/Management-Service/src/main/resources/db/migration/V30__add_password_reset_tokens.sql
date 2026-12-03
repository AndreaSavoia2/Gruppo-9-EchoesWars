-- Keep one outstanding reset link per account and persist only its SHA-256 token hash.
CREATE TABLE password_reset_tokens (
    user_id UUID PRIMARY KEY,
    token_hash VARCHAR(64) NOT NULL,
    issued_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    expires_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,

    CONSTRAINT uq_password_reset_tokens_hash UNIQUE (token_hash),
    CONSTRAINT fk_password_reset_tokens_user
        FOREIGN KEY (user_id) REFERENCES users (id)
        ON DELETE RESTRICT,
    CONSTRAINT ck_password_reset_tokens_hash
        CHECK (token_hash ~ '^[0-9a-f]{64}$'),
    CONSTRAINT ck_password_reset_tokens_expiration
        CHECK (expires_at > issued_at)
);

CREATE INDEX ix_password_reset_tokens_expiration
    ON password_reset_tokens (expires_at);

-- Preserve the existing reasons and admit password-reset revocations separately.
ALTER TABLE authentication_sessions
    DROP CONSTRAINT ck_authentication_sessions_revocation_reason,
    ADD CONSTRAINT ck_authentication_sessions_revocation_reason
        CHECK (
            revocation_reason IS NULL
            OR revocation_reason IN (
                'LOGOUT',
                'LOGOUT_ALL',
                'TOKEN_REUSE',
                'PASSWORD_CHANGE',
                'PASSWORD_RESET',
                'ADMIN_ACTION'
            )
        );
