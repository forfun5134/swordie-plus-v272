-- Jiangshi Versus Talismans 1: both chickens placed in Western Prairie supply Rooster Blood.
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant)
SELECT chicken.mobid, 4009360, 7500, 1, 1
FROM (SELECT 9600300 AS mobid UNION ALL SELECT 9600301) chicken
WHERE NOT EXISTS (
    SELECT 1 FROM mob_drops d WHERE d.mobid = chicken.mobid AND d.itemid = 4009360
);

-- Finding the Ingredients for Tae Sang: both concentrates drop from Lord Pirate PQ monsters.
-- Keep any existing rates and use the server's standard quest drop chance for new rows.
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant)
SELECT pirate.mobid, concentrate.itemid, 7500, 1, 1
FROM (
    SELECT 9300108 AS mobid UNION ALL SELECT 9300109 UNION ALL SELECT 9300110 UNION ALL SELECT 9300111
    UNION ALL SELECT 9300112 UNION ALL SELECT 9300113 UNION ALL SELECT 9300114 UNION ALL SELECT 9300115
    UNION ALL SELECT 9300116 UNION ALL SELECT 9300117 UNION ALL SELECT 9300118 UNION ALL SELECT 9300119
    UNION ALL SELECT 9300120 UNION ALL SELECT 9300121 UNION ALL SELECT 9300122 UNION ALL SELECT 9300123
    UNION ALL SELECT 9300124 UNION ALL SELECT 9300125 UNION ALL SELECT 9300126
) pirate
CROSS JOIN (SELECT 2022131 AS itemid UNION ALL SELECT 2022132) concentrate
WHERE NOT EXISTS (
    SELECT 1 FROM mob_drops d WHERE d.mobid = pirate.mobid AND d.itemid = concentrate.itemid
);
