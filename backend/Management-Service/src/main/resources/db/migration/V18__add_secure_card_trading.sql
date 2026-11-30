-- Secure, quantity-based friend-to-friend card trading.
--
-- The original trade table was only a scaffold.  This migration preserves its
-- identifiers and foreign keys while aligning the persisted lifecycle with the
-- application contract below.

ALTER TABLE users
    ADD COLUMN last_trade_completed_at TIMESTAMP(6) WITH TIME ZONE;

ALTER TABLE user_cards
    ADD COLUMN reserved_quantity INTEGER NOT NULL DEFAULT 0;

ALTER TABLE user_cards
    ADD CONSTRAINT chk_user_cards_reserved_quantity
        CHECK (reserved_quantity >= 0 AND reserved_quantity <= quantity);

-- The original status check allowed OPEN only, so remove it before translating
-- the persisted values below.
ALTER TABLE trades
    DROP CONSTRAINT IF EXISTS chk_trades_status;

-- OPEN was never exposed by a trading API.  It becomes the pending state used
-- by the transactional reservation flow.
UPDATE trades
SET status = 'PENDING'
WHERE status = 'OPEN';

-- Legacy scaffold rows did not necessarily carry an expiry.  Giving them the
-- original proposal lifetime keeps the upgrade deterministic and lets normal
-- expiry processing release them if they are still pending.
UPDATE trades
SET expires_at = created_at + INTERVAL '24 hours'
WHERE expires_at IS NULL OR expires_at <= created_at;

-- A one-for-one proposal cannot be reconstructed when the requested card is
-- absent.  Preserve that historical row as expired rather than allowing it to
-- remain actionable after the new contract is installed.
UPDATE trades
SET status = 'EXPIRED',
    completed_at = NULL
WHERE recipient_card_id IS NULL;

-- The new database backstop permits one pending outgoing trade per sender.
-- If an installation contains legacy duplicates, retain the newest one and
-- expire the rest.  The old scaffold had no reservations to release.
WITH ranked_pending_trades AS (
    SELECT id,
           ROW_NUMBER() OVER (
               PARTITION BY proposer_user_id
               ORDER BY created_at DESC, id DESC
           ) AS position
    FROM trades
    WHERE status = 'PENDING'
)
UPDATE trades trade
SET status = 'EXPIRED'
FROM ranked_pending_trades ranked
WHERE trade.id = ranked.id
  AND ranked.position > 1;

-- Completion time is meaningful only for completed exchanges.
UPDATE trades
SET completed_at = COALESCE(completed_at, updated_at, created_at)
WHERE status = 'COMPLETED'
  AND completed_at IS NULL;

UPDATE trades
SET completed_at = NULL
WHERE status <> 'COMPLETED'
  AND completed_at IS NOT NULL;

-- Trade lifecycle timestamps are instants. Existing timestamp-without-time-zone
-- values were written by the service as UTC.
ALTER TABLE trades
    ALTER COLUMN created_at TYPE TIMESTAMP(6) WITH TIME ZONE
        USING created_at AT TIME ZONE 'UTC',
    ALTER COLUMN updated_at TYPE TIMESTAMP(6) WITH TIME ZONE
        USING updated_at AT TIME ZONE 'UTC',
    ALTER COLUMN expires_at TYPE TIMESTAMP(6) WITH TIME ZONE
        USING expires_at AT TIME ZONE 'UTC',
    ALTER COLUMN completed_at TYPE TIMESTAMP(6) WITH TIME ZONE
        USING completed_at AT TIME ZONE 'UTC';

-- Preserve any already-completed legacy exchanges as the start of each
-- participant's rolling cooldown.
UPDATE users participant
SET last_trade_completed_at = latest_trade.completed_at
FROM (
    SELECT participant_id, MAX(completed_at) AS completed_at
    FROM (
        SELECT proposer_user_id AS participant_id, completed_at
        FROM trades
        WHERE status = 'COMPLETED'
        UNION ALL
        SELECT recipient_user_id AS participant_id, completed_at
        FROM trades
        WHERE status = 'COMPLETED'
    ) completed_trade_participants
    GROUP BY participant_id
) latest_trade
WHERE participant.id = latest_trade.participant_id;

ALTER TABLE trades
    ALTER COLUMN created_at DROP DEFAULT,
    ALTER COLUMN updated_at DROP DEFAULT,
    ALTER COLUMN status SET DEFAULT 'PENDING',
    ALTER COLUMN expires_at SET NOT NULL;

ALTER TABLE trades
    ADD CONSTRAINT chk_trades_status
        CHECK (status IN ('PENDING', 'COMPLETED', 'REJECTED', 'CANCELLED', 'EXPIRED')),
    ADD CONSTRAINT chk_trades_expiration
        CHECK (expires_at > created_at),
    ADD CONSTRAINT chk_trades_requested_card
        CHECK (status = 'EXPIRED' OR recipient_card_id IS NOT NULL),
    ADD CONSTRAINT chk_trades_completion
        CHECK (
            (status = 'COMPLETED' AND completed_at IS NOT NULL)
            OR (status <> 'COMPLETED' AND completed_at IS NULL)
        );

CREATE UNIQUE INDEX ux_trades_pending_proposer
    ON trades (proposer_user_id)
    WHERE status = 'PENDING';

CREATE INDEX ix_trades_pending_expiration
    ON trades (expires_at)
    WHERE status = 'PENDING';

CREATE INDEX ix_trades_recipient_status_created
    ON trades (recipient_user_id, status, created_at DESC, id DESC);

CREATE INDEX ix_trades_proposer_status_created
    ON trades (proposer_user_id, status, created_at DESC, id DESC);

-- Make lifecycle changes tamper-resistant even when a future application path
-- bypasses the service.  Terminal proposals are immutable, and new rows must
-- always start PENDING.
CREATE OR REPLACE FUNCTION enforce_trade_lifecycle()
    RETURNS TRIGGER
    LANGUAGE plpgsql
AS $$
BEGIN
    IF TG_OP = 'INSERT' THEN
        IF NEW.status <> 'PENDING' THEN
            RAISE EXCEPTION USING
                ERRCODE = '23514',
                MESSAGE = 'A trade proposal must be created in PENDING status.';
        END IF;
        RETURN NEW;
    END IF;

    IF OLD.status IN ('COMPLETED', 'REJECTED', 'CANCELLED', 'EXPIRED')
            AND NEW IS DISTINCT FROM OLD THEN
        RAISE EXCEPTION USING
            ERRCODE = '23514',
            MESSAGE = 'Terminal trade proposals are immutable.';
    END IF;

    IF OLD.status = 'PENDING'
            AND NEW.status NOT IN ('PENDING', 'COMPLETED', 'REJECTED', 'CANCELLED', 'EXPIRED') THEN
        RAISE EXCEPTION USING
            ERRCODE = '23514',
            MESSAGE = 'Invalid trade proposal status transition.';
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_trades_lifecycle ON trades;

CREATE TRIGGER trg_trades_lifecycle
    BEFORE INSERT OR UPDATE ON trades
    FOR EACH ROW
    EXECUTE FUNCTION enforce_trade_lifecycle();
