-- Correct the official VARKHUN starter composition. Apply the correction to the unowned template
-- and to personal VARKHUN starter decks selected before this migration, so the official deck is
-- consistent for every player. This is a server-side catalog correction, not a player edit.

DELETE FROM deck_factions deck_faction
USING decks deck
WHERE deck_faction.deck_id = deck.id
  AND deck.deck_type = 'STARTER'
  AND deck.starter_code = 'VARKHUN';

DELETE FROM deck_cards deck_card
USING decks deck
WHERE deck_card.deck_id = deck.id
  AND deck.deck_type = 'STARTER'
  AND deck.starter_code = 'VARKHUN';

WITH varkhun_cards(card_code, quantity) AS (
    VALUES
        ('OBL10', 1),
        ('DOM05', 2),
        ('DOM10', 3),
        ('OBL06', 1),
        ('OBL07', 3),
        ('DOM01', 1),
        ('DOM02', 3),
        ('DOM04', 1),
        ('DOM09', 2),
        ('DOM11', 3),
        ('OBL02', 3),
        ('OBL03', 2),
        ('OBL05', 2),
        ('OBL09', 3)
)
INSERT INTO deck_cards (deck_id, card_id, quantity)
SELECT deck.id, card.id, varkhun_card.quantity
FROM decks deck
CROSS JOIN varkhun_cards varkhun_card
JOIN cards card
    ON card.code = varkhun_card.card_code
WHERE deck.deck_type = 'STARTER'
  AND deck.starter_code = 'VARKHUN';

INSERT INTO deck_factions (deck_id, faction_id)
SELECT DISTINCT deck.id, card.faction_id
FROM decks deck
JOIN deck_cards deck_card
    ON deck_card.deck_id = deck.id
JOIN cards card
    ON card.id = deck_card.card_id
WHERE deck.deck_type = 'STARTER'
  AND deck.starter_code = 'VARKHUN';

DO $$
DECLARE
    invalid_deck_count INTEGER;
BEGIN
    SELECT COUNT(*)
    INTO invalid_deck_count
    FROM (
        SELECT
            deck.id,
            (
                SELECT COALESCE(SUM(deck_card.quantity), 0)
                FROM deck_cards deck_card
                WHERE deck_card.deck_id = deck.id
            ) AS total_cards,
            (
                SELECT COUNT(*)
                FROM deck_cards deck_card
                WHERE deck_card.deck_id = deck.id
            ) AS distinct_cards,
            (
                SELECT COALESCE(SUM(card.play_cost * deck_card.quantity), 0)
                FROM deck_cards deck_card
                JOIN cards card ON card.id = deck_card.card_id
                WHERE deck_card.deck_id = deck.id
            ) AS total_cost,
            (
                SELECT COUNT(*)
                FROM deck_factions deck_faction
                WHERE deck_faction.deck_id = deck.id
            ) AS faction_count
        FROM decks deck
        WHERE deck.deck_type = 'STARTER'
          AND deck.starter_code = 'VARKHUN'
    ) varkhun_totals
    WHERE total_cards <> 30
       OR distinct_cards <> 14
       OR total_cost <> 98
       OR faction_count <> 2;

    IF invalid_deck_count <> 0
            OR (SELECT COUNT(*) FROM decks
                WHERE deck_type = 'STARTER' AND starter_code = 'VARKHUN') = 0 THEN
        RAISE EXCEPTION 'VARKHUN starter deck correction is incomplete or invalid.';
    END IF;
END $$;
