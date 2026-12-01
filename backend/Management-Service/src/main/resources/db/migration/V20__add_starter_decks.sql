-- Official starter decks use the same Deck/DeckCard/DeckFaction model as personal decks.
-- Unowned STARTER rows are immutable templates; a selected starter is a separate owned STARTER row.

ALTER TABLE decks
    ADD COLUMN deck_type VARCHAR(20) NOT NULL DEFAULT 'CUSTOM',
    ADD COLUMN starter_code VARCHAR(20);

-- Only official templates are unowned. CUSTOM decks always retain their owner.
ALTER TABLE decks
    ALTER COLUMN user_id DROP NOT NULL;

ALTER TABLE decks
    ADD CONSTRAINT chk_decks_type_and_starter_code
        CHECK (
            (deck_type = 'CUSTOM' AND user_id IS NOT NULL AND starter_code IS NULL)
            OR (
                deck_type = 'STARTER'
                AND starter_code IS NOT NULL
                AND starter_code IN ('VARKHUN', 'AETHYRA', 'NYXARIS')
            )
        );

-- Preserve the existing custom-deck name semantics while allowing a selected starter to retain
-- its official name even when the player already has a custom deck with that name.
DROP INDEX ux_decks_user_name_not_deleted;

CREATE UNIQUE INDEX ux_decks_user_custom_name_not_deleted
    ON decks (user_id, name)
    WHERE deleted_at IS NULL AND deck_type = 'CUSTOM';

-- A starter choice is permanent. NULL user_id rows are the three global templates and are not
-- included by this index.
CREATE UNIQUE INDEX ux_decks_one_starter_per_user
    ON decks (user_id)
    WHERE deck_type = 'STARTER' AND user_id IS NOT NULL;

CREATE UNIQUE INDEX ux_decks_starter_template_code
    ON decks (starter_code)
    WHERE deck_type = 'STARTER' AND user_id IS NULL;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM deck_rules WHERE code = '1.0') THEN
        RAISE EXCEPTION 'The base deck rule (1.0) is required before starter decks are seeded.';
    END IF;
END $$;

INSERT INTO decks (user_id, deck_rule_id, name, status, deck_type, starter_code)
SELECT
    NULL,
    deck_rule.id,
    starter.name,
    'READY',
    'STARTER',
    starter.code
FROM deck_rules deck_rule
CROSS JOIN (
    VALUES
        ('VARKHUN', 'varkhun'),
        ('AETHYRA', 'aethyra'),
        ('NYXARIS', 'nyxaris')
) AS starter(code, name)
WHERE deck_rule.code = '1.0';

-- The composition is persisted through the normal deck_cards relationship, referenced by the
-- existing immutable catalog codes rather than by a Java enum or hard-coded application data.
WITH starter_cards(starter_code, card_code, quantity) AS (
    VALUES
        ('VARKHUN', 'OBL10', 1),
        ('VARKHUN', 'SAP02', 3),
        ('VARKHUN', 'SAP10', 3),
        ('VARKHUN', 'OBL07', 3),
        ('VARKHUN', 'SAP01', 2),
        ('VARKHUN', 'SAP04', 3),
        ('VARKHUN', 'SAP06', 1),
        ('VARKHUN', 'SAP12', 3),
        ('VARKHUN', 'OBL01', 3),
        ('VARKHUN', 'OBL02', 2),
        ('VARKHUN', 'OBL03', 2),
        ('VARKHUN', 'OBL04', 2),
        ('VARKHUN', 'OBL05', 2),

        ('AETHYRA', 'OBL10', 1),
        ('AETHYRA', 'SAP02', 3),
        ('AETHYRA', 'SAP10', 3),
        ('AETHYRA', 'OBL07', 3),
        ('AETHYRA', 'SAP01', 2),
        ('AETHYRA', 'SAP04', 3),
        ('AETHYRA', 'SAP06', 1),
        ('AETHYRA', 'SAP12', 3),
        ('AETHYRA', 'OBL01', 3),
        ('AETHYRA', 'OBL02', 2),
        ('AETHYRA', 'OBL03', 2),
        ('AETHYRA', 'OBL04', 2),
        ('AETHYRA', 'OBL05', 2),

        ('NYXARIS', 'OBL10', 1),
        ('NYXARIS', 'ING04', 1),
        ('NYXARIS', 'ING06', 2),
        ('NYXARIS', 'ING08', 2),
        ('NYXARIS', 'ING10', 1),
        ('NYXARIS', 'OBL06', 1),
        ('NYXARIS', 'OBL07', 1),
        ('NYXARIS', 'OBL08', 1),
        ('NYXARIS', 'ING01', 2),
        ('NYXARIS', 'ING02', 3),
        ('NYXARIS', 'ING03', 3),
        ('NYXARIS', 'ING05', 1),
        ('NYXARIS', 'OBL01', 2),
        ('NYXARIS', 'OBL03', 2),
        ('NYXARIS', 'OBL04', 2),
        ('NYXARIS', 'OBL05', 3),
        ('NYXARIS', 'OBL09', 2)
)
INSERT INTO deck_cards (deck_id, card_id, quantity)
SELECT template.id, card.id, starter_card.quantity
FROM starter_cards starter_card
JOIN decks template
    ON template.starter_code = starter_card.starter_code
    AND template.deck_type = 'STARTER'
    AND template.user_id IS NULL
JOIN cards card
    ON card.code = starter_card.card_code;

INSERT INTO deck_factions (deck_id, faction_id)
SELECT DISTINCT template.id, card.faction_id
FROM decks template
JOIN deck_cards deck_card
    ON deck_card.deck_id = template.id
JOIN cards card
    ON card.id = deck_card.card_id
WHERE template.deck_type = 'STARTER'
  AND template.user_id IS NULL;

-- Fail the migration if a catalog-code typo would create an incomplete template.
DO $$
DECLARE
    invalid_template_count INTEGER;
BEGIN
    SELECT COUNT(*)
    INTO invalid_template_count
    FROM (
        SELECT
            template.id,
            template.starter_code,
            (
                SELECT COALESCE(SUM(deck_card.quantity), 0)
                FROM deck_cards deck_card
                WHERE deck_card.deck_id = template.id
            ) AS total_cards,
            (
                SELECT COUNT(*)
                FROM deck_cards deck_card
                WHERE deck_card.deck_id = template.id
            ) AS distinct_cards,
            (
                SELECT COUNT(*)
                FROM deck_factions deck_faction
                WHERE deck_faction.deck_id = template.id
            ) AS faction_count
        FROM decks template
        WHERE template.deck_type = 'STARTER'
          AND template.user_id IS NULL
    ) template_totals
    WHERE total_cards <> 30
        OR distinct_cards <> CASE starter_code
                WHEN 'VARKHUN' THEN 13
                WHEN 'AETHYRA' THEN 13
                WHEN 'NYXARIS' THEN 17
            END
        OR faction_count <> 2;

    IF invalid_template_count <> 0
            OR (SELECT COUNT(*) FROM decks
                WHERE deck_type = 'STARTER' AND user_id IS NULL) <> 3 THEN
        RAISE EXCEPTION 'Starter deck seed is incomplete or invalid.';
    END IF;
END $$;
