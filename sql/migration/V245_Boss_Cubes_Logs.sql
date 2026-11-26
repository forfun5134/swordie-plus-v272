-- Boss cubes only where GMS kills dropped them (21 rows, 18 bosses): Mystical Cubes from Papulatus, Hilla, Von Bon, Crimson Queen,
-- Vellum, Von Leon and Arkarium, Hard Cubes from Lucid, Will, Slime, Lotus, Damien and Gloom, and a rare Solid Cube from Chaos Von Bon and
-- Crimson Queen. Chance = share of kills that dropped it, quantity = objects per kill. Bosses not seen killed on GMS keep no cubes.
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8500012, 2710033, 10000, 3, 3 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8500012 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8500022, 2710033, 10000, 15, 15 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8500022 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8870000, 2710033, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8870000 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8900103, 2710033, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8900103 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8910100, 2710033, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8910100 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8920106, 2710033, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8920106 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8930100, 2710033, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8930100 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8910000, 2710033, 10000, 13, 13 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8910000 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8910000, 2710039, 5000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8910000 AND itemid = 2710039);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8920006, 2710033, 10000, 13, 13 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8920006 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8920006, 2710039, 5000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8920006 AND itemid = 2710039);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8840007, 2710033, 10000, 2, 2 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8840007 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8860005, 2710033, 10000, 2, 2 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8860005 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8880156, 2710038, 10000, 2, 2 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8880156 AND itemid = 2710038);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8880167, 2710038, 10000, 3, 3 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8880167 AND itemid = 2710038);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8950113, 2710038, 10000, 2, 2 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8950113 AND itemid = 2710038);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8880726, 2710038, 10000, 2, 2 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8880726 AND itemid = 2710038);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8880725, 2710038, 10000, 5, 5 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8880725 AND itemid = 2710038);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8881153, 2710038, 10000, 5, 5 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8881153 AND itemid = 2710038);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8950112, 2710038, 10000, 4, 4 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8950112 AND itemid = 2710038);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8950116, 2710038, 10000, 3, 3 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8950116 AND itemid = 2710038);

-- Hard Magnus: Cursed and Accursed Horn Energy dropped in no GMS kill (the Tyrant gear is a real drop and stays).
DELETE FROM mob_drops WHERE mobid = 8880000 AND itemid IN (4033767, 4036105);

-- Arcane Symbol drops get a finer unit (per 10,000 of the table; was % of the table): old saved values times 100, an old default of 3 falls
-- back to the new default (6). Nodestone drops: the old default of 50 falls back to the new default (3).
INSERT INTO server_features (name, value, updated_by)
    SELECT 'arcane_symbol_chance', CAST(CAST(value AS UNSIGNED) * 100 AS CHAR), 'migration' FROM server_features
    WHERE name = 'arcane_symbol_drops' AND value REGEXP '^[0-9]+$' AND CAST(value AS UNSIGNED) <> 3
    ON DUPLICATE KEY UPDATE value = VALUES(value);
INSERT INTO server_features (name, value)
SELECT 'arcane_symbol_chance', CAST(CAST(value AS UNSIGNED) * 100 AS CHAR)
FROM server_features WHERE name = 'arcane_symbol_drops' AND value <> '3'
ON DUPLICATE KEY UPDATE value = VALUES(value);
DELETE FROM server_features WHERE name = 'arcane_symbol_drops';
DELETE FROM server_features WHERE name = 'nodestone_drops' AND value = '50';
