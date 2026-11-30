-- Card metadata now uses the images owned by its existing tier and school relations.
-- V21 remains immutable for databases where it has already been applied; this migration
-- moves any tier-frame image back to tiers before removing the transient relation.

ALTER TABLE tiers
    ADD COLUMN IF NOT EXISTS image_url VARCHAR(500);

ALTER TABLE schools
    ADD COLUMN IF NOT EXISTS image_url VARCHAR(500);

DO $$
BEGIN
    IF to_regclass('tier_frame') IS NOT NULL THEN
        EXECUTE '
            UPDATE tiers tier
            SET image_url = frame.image_url
            FROM tier_frame frame
            WHERE frame.code = tier.code
              AND frame.image_url IS NOT NULL
              AND tier.image_url IS NULL
        ';
    END IF;
END $$;

ALTER TABLE cards
    DROP CONSTRAINT IF EXISTS fk_cards_tier_frame;

DROP INDEX IF EXISTS ix_cards_tier_frame_id;

ALTER TABLE cards
    DROP COLUMN IF EXISTS tier_frame_id;

DROP TABLE IF EXISTS tier_frame;
