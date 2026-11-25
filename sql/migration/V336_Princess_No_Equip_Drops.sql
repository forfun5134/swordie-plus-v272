-- Princess No (9450022) equipment drops (KB2075). Item list: the v272 GMS Maple Guide reward list for her key
-- (contents-guide-rewards.tsv key 1004: Kanna's Treasure 1113155, Ayame's Treasure 1132275, Hayato's Treasure
-- 1152171); Kanna's Treasure also dropped in one GMS kill (GMS log, 20:12:15). No GMS rate is known, so the
-- rate is INFERRED: 2% each (chance 200), the same as the Ranmaru equipment rows in V146. Guarded so a rerun adds nothing.
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9450022, 1113155, 200, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9450022 AND itemid = 1113155);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9450022, 1132275, 200, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9450022 AND itemid = 1132275);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9450022, 1152171, 200, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9450022 AND itemid = 1152171);
