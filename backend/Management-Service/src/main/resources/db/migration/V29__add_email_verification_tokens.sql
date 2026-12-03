-- Keep one outstanding verification link per account; persist only the SHA-256 token hash.
CREATE TABLE email_verification_tokens (
    user_id UUID PRIMARY KEY,
    token_hash VARCHAR(64) NOT NULL,
    issued_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    expires_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,

    CONSTRAINT uq_email_verification_tokens_hash UNIQUE (token_hash),
    CONSTRAINT fk_email_verification_tokens_user
        FOREIGN KEY (user_id) REFERENCES users (id)
        ON DELETE RESTRICT,
    CONSTRAINT ck_email_verification_tokens_hash
        CHECK (token_hash ~ '^[0-9a-f]{64}$'),
    CONSTRAINT ck_email_verification_tokens_expiration
        CHECK (expires_at > issued_at)
);

CREATE INDEX ix_email_verification_tokens_expiration
    ON email_verification_tokens (expires_at);
