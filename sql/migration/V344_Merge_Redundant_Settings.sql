-- Epic Dungeon runs is one setting now: official, every character weekly or unlimited. Each world keeps what its two
-- old switches gave it.
INSERT IGNORE INTO world_feature_values (world_id, name, saved_value, default_value, updated_by)
SELECT world_id, 'epic_dungeon_runs',
       CASE WHEN MAX(name = 'epic_dungeon_unlimited' AND saved_value IN ('1', 'true', 'on', 'yes')) = 1 THEN 'unlimited'
            WHEN MAX(name = 'epic_dungeon_per_character' AND saved_value IN ('1', 'true', 'on', 'yes')) = 1 THEN 'per_character'
            ELSE 'official' END,
       CASE WHEN MAX(name = 'epic_dungeon_unlimited' AND default_value IN ('1', 'true', 'on', 'yes')) = 1 THEN 'unlimited'
            WHEN MAX(name = 'epic_dungeon_per_character' AND default_value IN ('1', 'true', 'on', 'yes')) = 1 THEN 'per_character'
            ELSE 'official' END,
       'migration'
FROM world_feature_values
WHERE name IN ('epic_dungeon_unlimited', 'epic_dungeon_per_character')
GROUP BY world_id;

INSERT IGNORE INTO server_features (name, value, updated_by)
SELECT 'epic_dungeon_runs',
       CASE WHEN MAX(name = 'epic_dungeon_unlimited' AND value IN ('1', 'true', 'on', 'yes')) = 1 THEN 'unlimited'
            WHEN MAX(name = 'epic_dungeon_per_character' AND value IN ('1', 'true', 'on', 'yes')) = 1 THEN 'per_character'
            ELSE 'official' END,
       'migration'
FROM server_features
WHERE name IN ('epic_dungeon_unlimited', 'epic_dungeon_per_character')
HAVING COUNT(*) > 0;

-- Settings folded into others: @job, @rebirth, @enhance, @sell, @shop, @storage, @optimize and @vmatrix follow their
-- service's setting, job advancements by quest only is how every character without a job path advances, character
-- slots follow Every slot open, and an equipment drop chance of 0 turns the equipment drops off.
DELETE FROM world_feature_values WHERE name IN ('job_advancement_by_quest_only', 'character_slot_limit',
    'equip_drop_catalog', 'epic_dungeon_per_character', 'epic_dungeon_unlimited', 'cmd_job', 'cmd_rebirth',
    'cmd_enhance', 'cmd_sell', 'cmd_shop', 'cmd_storage', 'cmd_optimize', 'cmd_vmatrix');
DELETE FROM server_features WHERE name IN ('job_advancement_by_quest_only', 'character_slot_limit',
    'equip_drop_catalog', 'epic_dungeon_per_character', 'epic_dungeon_unlimited', 'cmd_job', 'cmd_rebirth',
    'cmd_enhance', 'cmd_sell', 'cmd_shop', 'cmd_storage', 'cmd_optimize', 'cmd_vmatrix');
