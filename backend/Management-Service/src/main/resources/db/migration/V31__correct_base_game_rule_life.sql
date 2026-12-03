-- Basic rules start each player with 10 life points.
-- Keep earlier Flyway migrations immutable: correct existing BASE rules and the schema
-- default for any future rule version in this migration.
ALTER TABLE game_rule_versions
    ALTER COLUMN initial_life SET DEFAULT 10;

UPDATE game_rule_versions
SET initial_life = 10
WHERE code = 'BASE'
  AND version = 1
  AND initial_life <> 10;
