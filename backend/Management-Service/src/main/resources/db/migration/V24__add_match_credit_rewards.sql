-- Preserve the relationship between a match and the two ledger movements that reward its players.
ALTER TABLE matches
    ADD COLUMN credit_rewards_applied_at TIMESTAMP(6) WITHOUT TIME ZONE;

ALTER TABLE matches
    ADD CONSTRAINT chk_matches_credit_rewards_applied_only_when_completed
        CHECK (credit_rewards_applied_at IS NULL OR status = 'COMPLETED');

ALTER TABLE credit_transactions
    ADD COLUMN match_id BIGINT;

ALTER TABLE credit_transactions
    ADD CONSTRAINT fk_credit_transactions_match
        FOREIGN KEY (match_id) REFERENCES matches (id)
        ON DELETE RESTRICT ON UPDATE CASCADE;

-- A participant receives at most one match-reward movement for a given match.
CREATE UNIQUE INDEX ux_credit_transactions_match_wallet
    ON credit_transactions (match_id, wallet_id)
    WHERE match_id IS NOT NULL;
