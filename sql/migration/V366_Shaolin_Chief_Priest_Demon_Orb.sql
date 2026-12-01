-- Chief Priest (Sutra Depository - Top) drops the orb for quest 62034.
-- Item.wz marks the orb as quest-only. The guaranteed drop is a local rate choice.
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant)
SELECT 9601068, 4034736, 10000, 1, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9601068 AND itemid = 4034736);
