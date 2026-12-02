-- [Sengoku Warriors] Tailing Haruaki (68550), continued from V361: the Oda forces of Momijigahara 1-3 and Near
-- Momijigaoka (807010001-807010004: Oda Scout 9421511, Advanced Scout 9421512, Guardsman 9421513, Warrior 9421514) are
-- the ones "around Momijigaoka" on the quest's way out of Honnou-ji, and the Seasoned ones of V361 are a later map set.
-- They drop the Suspicious Fox Tail (4037459) too. They also had only their story quest items, so they get the meso,
-- potion, scroll and equipment rows of the donors V233 gave the area's other bare monsters.
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant)
SELECT m.mobid, 4037459, 7500, 1, 1 FROM (
    SELECT 9421511 AS mobid UNION ALL SELECT 9421512 UNION ALL SELECT 9421513 UNION ALL SELECT 9421514
) m
WHERE NOT EXISTS (SELECT 1 FROM (SELECT mobid, itemid FROM mob_drops) b WHERE b.mobid = m.mobid AND b.itemid = 4037459);

INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT m.mobid, a.itemid, a.chance, a.minquant, a.maxquant
FROM mob_drops a JOIN (
    SELECT 9421511 AS mobid, 8630012 AS donor
    UNION ALL SELECT 9421512 AS mobid, 8630012 AS donor
    UNION ALL SELECT 9421513 AS mobid, 8630013 AS donor
    UNION ALL SELECT 9421514 AS mobid, 8630013 AS donor
) m ON a.mobid = m.donor
WHERE (a.itemid DIV 10000 IN (200, 201, 202, 204) OR a.itemid < 2000000)
AND NOT EXISTS (SELECT 1 FROM (SELECT mobid, itemid FROM mob_drops) b WHERE b.mobid = m.mobid AND b.itemid = a.itemid);
