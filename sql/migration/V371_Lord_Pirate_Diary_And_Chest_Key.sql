-- Captain Lord Pirate: the diary unlocks the quest and the key opens the chest on the next run.
-- Use the server's usual quest-drop rate for newly added rows.
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant)
SELECT 9300119, pirate.itemid, 7500, 1, 1
FROM (SELECT 4031437 AS itemid UNION ALL SELECT 4031438) pirate
WHERE NOT EXISTS (
    SELECT 1 FROM mob_drops d WHERE d.mobid = 9300119 AND d.itemid = pirate.itemid
);
