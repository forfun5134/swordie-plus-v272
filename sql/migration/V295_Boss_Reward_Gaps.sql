-- Boss rewards player logs and the material tables give evidence for (estimates, not official chances).
-- Will's Cursed Spellbook Selection Box: 5% was ten times the other pitched items; a player log of Hard Will clears saw 3 in 182 at about +400% drop rate, which is the pitched family's 0.4% before the drop rate.
-- Mitra's Rage Selection Box: the same log saw 7 in about 80 Hard Seren clears and 5 in 30 Extreme clears at about +400% drop rate, before v269 (a listed chance times 5.12 then): 1.71% and 3.25% before the drop rate.
-- Malefic Star's Eternal crafting material, missing until now: 6 Blissful Fantasy Fragments on Normal and 18 Blissful Fantasy Shards on Hard, the Interactive party amounts of the material's acquisition table, every clear like the other bosses' materials.
UPDATE mob_drops SET chance = 40 WHERE mobid = 8950115 AND itemid = 2633926 AND chance = 500 AND minquant = 1 AND maxquant = 1;
UPDATE mob_drops SET chance = 171 WHERE mobid = 8880614 AND itemid = 2633927 AND chance = 50 AND minquant = 1 AND maxquant = 1;
UPDATE mob_drops SET chance = 325 WHERE mobid = 8880664 AND itemid = 2633927 AND chance = 50 AND minquant = 1 AND maxquant = 1;
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8881904, 2831408, 10000, 6, 6 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8881904 AND itemid = 2831408);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8881954, 2831103, 10000, 18, 18 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8881954 AND itemid = 2831103);
