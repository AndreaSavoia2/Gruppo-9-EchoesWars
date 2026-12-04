-- V12 inserted explicit IDs into these identity columns without advancing their
-- sequences. Keep each sequence ahead of both its rows and its current value.
LOCK TABLE factions, schools, tiers, effects, packages, package_versions, package_pull_rules
    IN SHARE ROW EXCLUSIVE MODE;

SELECT setval(
    pg_get_serial_sequence('factions', 'id'),
    GREATEST(COALESCE((SELECT MAX(id) FROM factions), 0), (SELECT last_value FROM factions_id_seq)),
    TRUE
);

SELECT setval(
    pg_get_serial_sequence('schools', 'id'),
    GREATEST(COALESCE((SELECT MAX(id) FROM schools), 0), (SELECT last_value FROM schools_id_seq)),
    TRUE
);

SELECT setval(
    pg_get_serial_sequence('tiers', 'id'),
    GREATEST(COALESCE((SELECT MAX(id) FROM tiers), 0), (SELECT last_value FROM tiers_id_seq)),
    TRUE
);

SELECT setval(
    pg_get_serial_sequence('effects', 'id'),
    GREATEST(COALESCE((SELECT MAX(id) FROM effects), 0), (SELECT last_value FROM effects_id_seq)),
    TRUE
);

SELECT setval(
    pg_get_serial_sequence('packages', 'id'),
    GREATEST(COALESCE((SELECT MAX(id) FROM packages), 0), (SELECT last_value FROM packages_id_seq)),
    TRUE
);

SELECT setval(
    pg_get_serial_sequence('package_versions', 'id'),
    GREATEST(COALESCE((SELECT MAX(id) FROM package_versions), 0), (SELECT last_value FROM package_versions_id_seq)),
    TRUE
);

SELECT setval(
    pg_get_serial_sequence('package_pull_rules', 'id'),
    GREATEST(COALESCE((SELECT MAX(id) FROM package_pull_rules), 0), (SELECT last_value FROM package_pull_rules_id_seq)),
    TRUE
);
