-- Preserve rejected and removed friendship cycles while allowing a new request
-- for the same canonical user pair. Only a pending request or accepted friendship
-- reserves the pair.
CREATE UNIQUE INDEX ux_friendships_active_pair
    ON friendships (user_a_id, user_b_id)
    WHERE status IN ('PENDING', 'ACCEPTED');

ALTER TABLE friendships
    DROP CONSTRAINT uq_friendships_pair;
