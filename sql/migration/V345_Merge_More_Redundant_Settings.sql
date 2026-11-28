-- Cubes and flames from monsters have one setting now: a chance of 0 turns them off. A world (or server) that had
-- them switched off gets a chance of 0, so it keeps dropping none.
INSERT IGNORE INTO world_feature_values (world_id, name, saved_value, default_value, updated_by)
SELECT world_id, 'mob_cube_flame_chance', '0', '0', 'migration'
FROM world_feature_values
WHERE name = 'cube_flame_drops' AND saved_value IN ('0', 'false', 'off', 'no');

UPDATE world_feature_values c
JOIN world_feature_values f ON f.world_id = c.world_id AND f.name = 'cube_flame_drops'
SET c.saved_value = IF(f.saved_value IN ('0', 'false', 'off', 'no'), '0', c.saved_value),
    c.default_value = IF(f.default_value IN ('0', 'false', 'off', 'no'), '0', c.default_value),
    c.updated_by = 'migration'
WHERE c.name = 'mob_cube_flame_chance'
  AND (f.saved_value IN ('0', 'false', 'off', 'no') OR f.default_value IN ('0', 'false', 'off', 'no'));

INSERT INTO server_features (name, value, updated_by)
SELECT 'mob_cube_flame_chance', '0', 'migration'
FROM server_features
WHERE name = 'cube_flame_drops' AND value IN ('0', 'false', 'off', 'no')
ON DUPLICATE KEY UPDATE value = '0', updated_by = 'migration';

-- Piece boxes are turned off with a chance of 0; the count starts at 1. A count of 0 becomes a chance of 0.
UPDATE world_feature_values c
JOIN world_feature_values n ON n.world_id = c.world_id AND n.name = 'piece_boxes'
SET c.saved_value = IF(n.saved_value = '0', '0', c.saved_value),
    c.default_value = IF(n.default_value = '0', '0', c.default_value),
    c.updated_by = 'migration'
WHERE c.name = 'piece_box_chance' AND (n.saved_value = '0' OR n.default_value = '0');

INSERT IGNORE INTO world_feature_values (world_id, name, saved_value, default_value, updated_by)
SELECT world_id, 'piece_box_chance', '0', '0', 'migration'
FROM world_feature_values
WHERE name = 'piece_boxes' AND saved_value = '0';

UPDATE world_feature_values SET saved_value = IF(saved_value = '0', '1', saved_value),
    default_value = IF(default_value = '0', '1', default_value), updated_by = 'migration'
WHERE name = 'piece_boxes' AND (saved_value = '0' OR default_value = '0');

INSERT INTO server_features (name, value, updated_by)
SELECT 'piece_box_chance', '0', 'migration'
FROM server_features
WHERE name = 'piece_boxes' AND value = '0'
ON DUPLICATE KEY UPDATE value = '0', updated_by = 'migration';

UPDATE server_features SET value = '1', updated_by = 'migration' WHERE name = 'piece_boxes' AND value = '0';

-- Settings folded into others: @burning follows the Burning settings, @str/@dex/@int/@luk always work like @menu's
-- Ability points page, and the cube and flame chance alone turns monster cubes and flames on and off.
DELETE FROM world_feature_values WHERE name IN ('cube_flame_drops', 'cmd_burning', 'cmd_stats');
DELETE FROM server_features WHERE name IN ('cube_flame_drops', 'cmd_burning', 'cmd_stats');
