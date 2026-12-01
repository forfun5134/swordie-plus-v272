-- [Princess No] Takeda Shingen's Request 2 (58903) needs 3 Contaminated Goblin Detritus (4009286) from the Contaminated
-- Goblins (9450026, 9450027) of the Hidden Fields of Momijigaoka (811000004-811000006), but nothing dropped them. GMS
-- 272.3 (packet capture Princess-No-01, 2026-11-28): 18 dropped from 60 goblins, about 30%.
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant)
SELECT m.mobid, 4009286, 3000, 1, 1 FROM (SELECT 9450026 AS mobid UNION ALL SELECT 9450027) m
WHERE NOT EXISTS (SELECT 1 FROM (SELECT mobid, itemid FROM mob_drops) b WHERE b.mobid = m.mobid AND b.itemid = 4009286);
