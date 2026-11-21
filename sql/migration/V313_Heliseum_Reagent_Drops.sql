-- [Heliseum] Goodbye Seal (38848) asks for 30 Purple Reagents (4037225) from the Purple Reagent Rock (2400118) and
-- 20 Red Reagents (4037226) from the Red Reagent Rock (2400119), Treglow's Laboratory B2 (Quest.wz, String/Mob.img,
-- Map.wz 401052100-401052102); nothing dropped them. 60%, the GMS rate of a monster's first etc item (V276): GMS kills
-- in the laboratory gave 50 Purple Reagents from 85 rocks, 46 Red Reagents from 68 and 89 Broken Flasks from the 153.
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 2400118, 4037225, 6000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 2400118 AND itemid = 4037225);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 2400119, 4037226, 6000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 2400119 AND itemid = 4037226);
