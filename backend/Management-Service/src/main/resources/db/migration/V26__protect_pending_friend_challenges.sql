-- A pair of friends can have at most one open challenge at a time, regardless of
-- which participant sent it. Accepted and closed challenges remain in the history.
CREATE UNIQUE INDEX ux_challenges_pending_pair
    ON challenges (
        LEAST(challenger_user_id, challenged_user_id),
        GREATEST(challenger_user_id, challenged_user_id)
    )
    WHERE status = 'PENDING';

CREATE INDEX ix_challenges_received_pending
    ON challenges (challenged_user_id, created_at DESC, id DESC)
    WHERE status = 'PENDING';

CREATE INDEX ix_challenges_sent_pending
    ON challenges (challenger_user_id, created_at DESC, id DESC)
    WHERE status = 'PENDING';
