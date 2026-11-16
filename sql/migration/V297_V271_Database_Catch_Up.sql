-- V287, V288 and V290 once more: a v271.5 database has its own V287-V292 (the rows of V289, V291, V292 and V294-V296
-- here), so it never ran them. Each is a no-op where it already ran.
UPDATE characterstats cs
LEFT JOIN avatardata ad ON ad.characterstat = cs.id
LEFT JOIN characters c ON c.avatardata = ad.id
LEFT JOIN (SELECT questmanager_id, MIN(completedtime) AS first_done
           FROM quests
           WHERE completedtime > '2000-01-01'
           GROUP BY questmanager_id) q ON q.questmanager_id = c.questmanager
SET cs.createdtime = LEAST(cs.lastlevelobtainedtime, COALESCE(q.first_done, cs.lastlevelobtainedtime))
WHERE cs.createdtime IS NULL;
SET @character_reserved_delete_sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='characters' AND column_name='reserveddelete')=0,
    'ALTER TABLE characters ADD COLUMN reserveddelete BIGINT NULL', 'SET @character_reserved_delete_noop = 1');
PREPARE character_reserved_delete_statement FROM @character_reserved_delete_sql;
EXECUTE character_reserved_delete_statement;
DEALLOCATE PREPARE character_reserved_delete_statement;
UPDATE world_registry SET name = 'Challenger' WHERE world_id = 52 AND name = 'Challenger-Heroic';
UPDATE world_registry SET name = 'Burning' WHERE world_id = 48 AND name = 'Challenger-Interactive';
