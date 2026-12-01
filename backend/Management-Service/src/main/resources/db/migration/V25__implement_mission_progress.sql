-- Mission progress is persisted separately from the catalog definition so every account can
-- advance all cumulative missions at the same time.
ALTER TABLE missions
    ADD COLUMN target_progress BIGINT NOT NULL DEFAULT 1,
    ADD COLUMN secondary_target_progress BIGINT NOT NULL DEFAULT 0;

ALTER TABLE missions
    ADD CONSTRAINT chk_missions_target_progress CHECK (target_progress > 0),
    ADD CONSTRAINT chk_missions_secondary_target_progress CHECK (secondary_target_progress >= 0);

ALTER TABLE user_missions
    ALTER COLUMN completed_at DROP DEFAULT,
    ALTER COLUMN completed_at DROP NOT NULL,
    ADD COLUMN progress BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN secondary_progress BIGINT NOT NULL DEFAULT 0;

ALTER TABLE user_missions
    ADD CONSTRAINT chk_user_missions_progress CHECK (progress >= 0),
    ADD CONSTRAINT chk_user_missions_secondary_progress CHECK (secondary_progress >= 0);

INSERT INTO missions (
        code,
        name_it,
        name_en,
        description_it,
        description_en,
        reward_credits,
        target_progress,
        secondary_target_progress,
        is_active
    )
VALUES
    (
        'FIRST_DUEL',
        'Il Primo Duello',
        'The First Duel',
        'Vinci 2 partite.',
        'Win 2 matches.',
        5,
        2,
        0,
        TRUE
    ),
    (
        'STRATEGY_CHANGE',
        'Cambio di Strategia',
        'Change of Strategy',
        'Gioca 3 partite usando almeno 2 combinazioni diverse di Echi.',
        'Play 3 matches using at least 2 different Echo combinations.',
        5,
        3,
        2,
        TRUE
    ),
    (
        'REMATCH',
        'La Rivincita',
        'The Rematch',
        'Vinci una partita dopo averne persa almeno una.',
        'Win a match after losing at least one.',
        5,
        1,
        0,
        TRUE
    ),
    (
        'ARCHITECT_OF_ECHOES',
        'Architetto degli Echi',
        'Echo Architect',
        'Crea 2 mazzi validi con combinazioni di Echi differenti.',
        'Create 2 valid decks with different Echo combinations.',
        5,
        2,
        0,
        TRUE
    ),
    (
        'VICTORY_HUNTER',
        'Cacciatore di Vittorie',
        'Victory Hunter',
        'Ottieni 3 vittorie con lo stesso mazzo.',
        'Get 3 victories with the same deck.',
        5,
        3,
        0,
        TRUE
    ),
    (
        'BROKEN_BALANCE',
        'Equilibrio Spezzato',
        'Broken Balance',
        'Vinci almeno una partita con 3 combinazioni diverse di Echi.',
        'Win at least one match with 3 different Echo combinations.',
        10,
        3,
        0,
        TRUE
    ),
    (
        'COLLECTOR',
        'Il Collezionista',
        'The Collector',
        'Possiedi almeno 12 carte differenti nella collezione.',
        'Own at least 12 different cards in your collection.',
        10,
        12,
        0,
        TRUE
    ),
    (
        'FIRST_PACT',
        'Il Primo Patto',
        'The First Pact',
        'Completa uno scambio nel Mercato degli Echi.',
        'Complete a trade in the Echoes Market.',
        10,
        1,
        0,
        TRUE
    ),
    (
        'TIRELESS_STRATEGIST',
        'Stratega Instancabile',
        'Tireless Strategist',
        'Ottieni 5 vittorie complessive con un mazzo che hai creato.',
        'Get 5 total victories with a deck you created.',
        10,
        5,
        0,
        TRUE
    ),
    (
        'MASTER_OF_COMBINATIONS',
        'Maestro delle Combinazioni',
        'Master of Combinations',
        'Vinci con 4 combinazioni differenti di Echi.',
        'Win with 4 different Echo combinations.',
        15,
        4,
        0,
        TRUE
    ),
    (
        'ARENA_DOMINATOR',
        'Dominatore dell’Arena',
        'Arena Dominator',
        'Vinci 20 partite complessive.',
        'Win 20 matches in total.',
        15,
        20,
        0,
        TRUE
    ),
    (
        'RESONANT_LEGEND',
        'Leggenda Risonante',
        'Resonant Legend',
        'Vinci almeno una partita con 6 combinazioni differenti di Echi.',
        'Win at least one match with 6 different Echo combinations.',
        30,
        6,
        0,
        TRUE
    )
ON CONFLICT (code) DO UPDATE SET
    name_it = EXCLUDED.name_it,
    name_en = EXCLUDED.name_en,
    description_it = EXCLUDED.description_it,
    description_en = EXCLUDED.description_en,
    reward_credits = EXCLUDED.reward_credits,
    target_progress = EXCLUDED.target_progress,
    secondary_target_progress = EXCLUDED.secondary_target_progress,
    is_active = EXCLUDED.is_active;

-- Rows written by the previous completion-only model represented completed missions. Preserve
-- that state while making their progress visible after the migration.
UPDATE user_missions user_mission
SET progress = mission.target_progress,
    secondary_progress = mission.secondary_target_progress
FROM missions mission
WHERE user_mission.mission_id = mission.id
  AND user_mission.completed_at IS NOT NULL;
