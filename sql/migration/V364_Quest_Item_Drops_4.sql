-- Quest items that no monster dropped, so their quests couldn't be finished: nothing else gives them either (no
-- quest reward, shop or script). The monster comes from each quest's own text in Quest.wz (QuestInfo.img) and the
-- item's description in String.wz, which name it; the monster ids are the ones Map.wz places in the quest's maps.
-- Same format and chance as V115/V151/V363: quest items only drop for characters that have the quest; each insert is
-- skipped if the drop already exists.

-- 3278 Pixies' Cloud Pieces - 20 Cloud Fragments and the Necklace Chain ("a strand dropped by a Pixie") from the
-- Star Pixies (200010000, 200020000), Lunar Pixies (200040000, 200050000) and Luster Pixies (200070000, 200080000)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 3230200, 4037252, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 3230200 AND itemid = 4037252);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 4230106, 4037252, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 4230106 AND itemid = 4037252);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 5120000, 4037252, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 5120000 AND itemid = 4037252);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 3230200, 4037254, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 3230200 AND itemid = 4037254);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 4230106, 4037254, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 4230106 AND itemid = 4037254);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 5120000, 4037254, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 5120000 AND itemid = 4037254);
-- 36351 [Ellin Forest] A Shabby Bouquet - the Tree Rod Vine from the Tree Rods of Mossy Tree Forest (300010000)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 4250001, 4036855, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 4250001 AND itemid = 4036855);
-- 36783 [Tallahart] Phantasmal Crystal Ball - 30 Soul Residue from Ash-Devouring Souls and Silence-Swallowing Souls
-- (410013620-410013624)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8645460, 4037383, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8645460 AND itemid = 4037383);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8645461, 4037383, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8645461 AND itemid = 4037383);
-- 36785 [Tallahart] Crystal Clear - 30 Soul Residue from Judges of Storms and Executors of Eternity (410013643-410013648)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8645462, 4037384, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8645462 AND itemid = 4037384);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8645463, 4037384, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8645463 AND itemid = 4037384);
-- 36801 [Tallahart] The Pendant is Key - the Priest's Pendant from the Soul Slayers of Fate-Fields of Providence
-- (410013640-410013642)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8645466, 4037388, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8645466 AND itemid = 4037388);
-- 38734 A Clue in the East - 10 Blue Flames ("inside a lantern carried by the Blue Flame Nightghost") from the Blue
-- Lantern Nightghosts of Western Sefirot Outskirts (309000039), where the quest sends you
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8230083, 4037215, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8230083 AND itemid = 4037215);
-- 38737 A Clue in the South - 10 Orange Flames from the Orange Lantern Nightghosts of Eastern Sefirot Outskirts (309000038)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8230084, 4037216, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8230084 AND itemid = 4037216);
