-- Align the catalog tables with the desktop/mobile icon and tier artwork fields.
-- Earlier Flyway migrations remain unchanged for databases where they already ran.
ALTER TABLE factions
    ADD COLUMN icon_desk_url VARCHAR(500),
    ADD COLUMN icon_mobile_url VARCHAR(500);

ALTER TABLE schools
    ADD COLUMN icon_desk_url VARCHAR(500),
    ADD COLUMN icon_mobile_url VARCHAR(500);

ALTER TABLE tiers
    ADD COLUMN frame_url VARCHAR(500),
    ADD COLUMN mask_url VARCHAR(500);

-- Seed URLs use the Garage virtual-hosted bucket and the filenames in seed-images.
UPDATE factions
SET icon_desk_url = 'http://echoeswar-images.web.garage.localhost:3902/images/faction_icons/'
                        || code || '_DESK_400x400.webp',
    icon_mobile_url = 'http://echoeswar-images.web.garage.localhost:3902/images/faction_icons/'
                          || code || '_MOBILE_100x100.webp'
WHERE code IN ('DOMINION', 'WISDOM', 'OBLIVION', 'DECEPTION');

UPDATE schools
SET icon_desk_url = 'http://echoeswar-images.web.garage.localhost:3902/images/school_icons/'
                        || code || '_DESK_400x400.webp',
    icon_mobile_url = 'http://echoeswar-images.web.garage.localhost:3902/images/school_icons/'
                          || code || '_MOBILE_100x100.webp'
WHERE code IN ('WARRIOR', 'MAGE', 'ROGUE');

UPDATE tiers
SET frame_url = 'http://echoeswar-images.web.garage.localhost:3902/images/frames/'
                    || code || '.webp',
    mask_url = 'http://echoeswar-images.web.garage.localhost:3902/images/masks/'
                   || code || '.webp'
WHERE code IN ('COMMON', 'RARE', 'LEGENDARY');

-- Convert legacy relative illustration paths and URLs created with the old local default.
-- Other absolute URLs, including custom uploads on external hosts, are preserved.
UPDATE cards
SET image_url = 'http://echoeswar-images.web.garage.localhost:3902/' || image_url
WHERE image_url LIKE 'images/illustrations/%';

UPDATE cards
SET image_url = REPLACE(
        image_url,
        'http://localhost:3902/images/illustrations/',
        'http://echoeswar-images.web.garage.localhost:3902/images/illustrations/'
    )
WHERE image_url LIKE 'http://localhost:3902/images/illustrations/%';

-- The old single-image columns are replaced by the fields mapped by School and Tier.
ALTER TABLE schools DROP COLUMN image_url;
ALTER TABLE tiers DROP COLUMN image_url;
