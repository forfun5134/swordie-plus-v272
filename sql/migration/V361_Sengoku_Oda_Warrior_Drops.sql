-- [Sengoku Warriors] Tailing Haruaki (68550) needs 30 Suspicious Fox Tails (4037459) "from the area around Momijigaoka",
-- but nothing dropped them, and the Oda Warriors of Near Momijigaoka 1-3 (811000001-811000003: 9450024, 9450025) had
-- no mesos or items either. Fox tails from both, at the rate of the other story quest items; mesos, potions, scrolls and
-- equipment from the donors V233 gave the neighbouring Hidden Field of Momijigaoka monsters (9450026, 9450027).
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant)
SELECT m.mobid, 4037459, 7500, 1, 1 FROM (SELECT 9450024 AS mobid UNION ALL SELECT 9450025) m
WHERE NOT EXISTS (SELECT 1 FROM (SELECT mobid, itemid FROM mob_drops) b WHERE b.mobid = m.mobid AND b.itemid = 4037459);

INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT m.mobid, a.itemid, a.chance, a.minquant, a.maxquant
FROM mob_drops a JOIN (
    SELECT 9450024 AS mobid, 8630012 AS donor
    UNION ALL SELECT 9450025 AS mobid, 8630013 AS donor
) m ON a.mobid = m.donor
WHERE (a.itemid DIV 10000 IN (200, 201, 202, 204) OR a.itemid < 2000000)
AND NOT EXISTS (SELECT 1 FROM (SELECT mobid, itemid FROM mob_drops) b WHERE b.mobid = m.mobid AND b.itemid = a.itemid);
