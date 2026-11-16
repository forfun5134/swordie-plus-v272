-- Boss drops GMS v271 kills show that no table had: Black Mage's Henchman Emblem (Chaos Zakum, Chaos Horntail; three drop objects per kill), Sol Erda Energy
-- and White Grand Piano Blueprint (Chosen Seren Hard), Arcane Umbra Armor Box (Gloom Chaos), Fallen Heart Tree Key (Gollux heart). Chances follow the share of kills.

INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8800102, 4001450, 10000, 3, 3 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8800102 AND itemid = 4001450);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8810118, 4001450, 10000, 3, 3 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8810118 AND itemid = 4001450);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8810122, 4001450, 10000, 3, 3 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8810122 AND itemid = 4001450);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8880614, 2636421, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8880614 AND itemid = 2636421);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8880614, 4009527, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8880614 AND itemid = 4009527);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8644655, 2830571, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8644655 AND itemid = 2830571);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9601461, 4033982, 4000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9601461 AND itemid = 4033982);

-- Items V146 took off the bosses, back as GMS drops them: crafting recipes, Elixirs, Potential Scrolls and the boss cubes
-- (Mystical from Zakum on, Hard from Lucid's era, Solid on a few). Chance = share of kills that dropped it, quantity = objects per kill.
-- Arkarium
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8860000, 2710033, 10000, 3, 3 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8860000 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8860000, 2511130, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8860000 AND itemid = 2511130);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8860000, 2511129, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8860000 AND itemid = 2511129);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8860000, 2000005, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8860000 AND itemid = 2000005);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8860000, 2511128, 9167, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8860000 AND itemid = 2511128);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8860000, 2512052, 8333, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8860000 AND itemid = 2512052);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8860000, 2512049, 5833, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8860000 AND itemid = 2512049);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8860000, 2512050, 4167, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8860000 AND itemid = 2512050);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8860000, 2511127, 1667, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8860000 AND itemid = 2511127);
-- Chaos Horntail
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8810122, 2710033, 10000, 2, 2 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8810122 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8810122, 2000005, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8810122 AND itemid = 2000005);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8810122, 2710039, 5000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8810122 AND itemid = 2710039);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8810122, 2512063, 5000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8810122 AND itemid = 2512063);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8810122, 2512040, 5000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8810122 AND itemid = 2512040);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8810122, 2710038, 2500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8810122 AND itemid = 2710038);
-- Chaos Pierre
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8900003, 2710033, 10000, 13, 13 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8900003 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8900003, 2000005, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8900003 AND itemid = 2000005);
-- Chaos Pink Bean
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8820212, 2710033, 10000, 9, 9 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8820212 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8820212, 2000005, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8820212 AND itemid = 2000005);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8820212, 2512051, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8820212 AND itemid = 2512051);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8820212, 2512052, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8820212 AND itemid = 2512052);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8820212, 2512049, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8820212 AND itemid = 2512049);
-- Chaos Vellum
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8930000, 2710033, 10000, 15, 15 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8930000 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8930000, 2000005, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8930000 AND itemid = 2000005);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8930000, 2710039, 4286, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8930000 AND itemid = 2710039);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8930000, 2049401, 2857, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8930000 AND itemid = 2049401);
-- Chaos Zakum
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8800102, 2710033, 10000, 12, 12 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8800102 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8800102, 2000005, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8800102 AND itemid = 2000005);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8800102, 2710039, 5000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8800102 AND itemid = 2710039);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8800102, 2512063, 5000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8800102 AND itemid = 2512063);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8800102, 2512062, 3000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8800102 AND itemid = 2512062);
-- Chosen Seren's Treasure Chest
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8880614, 2710038, 10000, 6, 6 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8880614 AND itemid = 2710038);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8880614, 2710033, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8880614 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8880614, 2000005, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8880614 AND itemid = 2000005);
-- Cygnus
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8850011, 2710033, 10000, 11, 11 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8850011 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8850011, 2512049, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8850011 AND itemid = 2512049);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8850011, 2510249, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8850011 AND itemid = 2510249);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8850011, 2510255, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8850011 AND itemid = 2510255);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8850011, 2512052, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8850011 AND itemid = 2512052);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8850011, 2510259, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8850011 AND itemid = 2510259);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8850011, 2512051, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8850011 AND itemid = 2512051);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8850011, 2510256, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8850011 AND itemid = 2510256);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8850011, 2000005, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8850011 AND itemid = 2000005);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8850011, 2510257, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8850011 AND itemid = 2510257);
-- Gloom Core (Chaos)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8950117, 2710038, 10000, 5, 5 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8950117 AND itemid = 2710038);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8950117, 2003587, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8950117 AND itemid = 2003587);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8950117, 2000005, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8950117 AND itemid = 2000005);
-- Gollux's Corrupted Heart
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9601461, 2710033, 10000, 8, 8 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9601461 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9601461, 2000005, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9601461 AND itemid = 2000005);
-- Gollux: Abdomen
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9390612, 2000005, 10000, 6, 6 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9390612 AND itemid = 2000005);
-- Lose Control Heaven Core (Normal)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8881103, 2710038, 10000, 3, 3 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8881103 AND itemid = 2710038);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8881103, 2000005, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8881103 AND itemid = 2000005);
-- Lost Light Mirror (Hard)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8950115, 2000005, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8950115 AND itemid = 2000005);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8950115, 2710039, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8950115 AND itemid = 2710039);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8950115, 2003587, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8950115 AND itemid = 2003587);
-- Magnus
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8880000, 2710033, 10000, 14, 14 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8880000 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8880000, 2000005, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8880000 AND itemid = 2000005);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8880000, 2049401, 6364, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8880000 AND itemid = 2049401);
-- Mitsuhide's Sword
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9601938, 2000005, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9601938 AND itemid = 2000005);
-- Mori Ranmaru
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9421589, 2710033, 10000, 3, 3 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9421589 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9421589, 2000005, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9421589 AND itemid = 2000005);
-- Pink Bean
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8820001, 2710033, 10000, 2, 2 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8820001 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8820001, 2512051, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8820001 AND itemid = 2512051);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8820001, 2512052, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8820001 AND itemid = 2512052);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8820001, 2512050, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8820001 AND itemid = 2512050);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8820001, 2512049, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8820001 AND itemid = 2512049);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8820001, 2000005, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8820001 AND itemid = 2000005);
-- Princess No
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9450022, 2000005, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9450022 AND itemid = 2000005);
-- Restrained Sword of Destruction (Normal)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8950111, 2710038, 10000, 2, 2 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8950111 AND itemid = 2710038);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8950111, 2000005, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8950111 AND itemid = 2000005);
-- Silver-Haired Hilla
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8870100, 2710033, 10000, 9, 9 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8870100 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8870100, 2710038, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8870100 AND itemid = 2710038);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8870100, 2000005, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8870100 AND itemid = 2000005);
-- Verus Hilla Treasure Chest
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8950121, 2710038, 10000, 6, 6 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8950121 AND itemid = 2710038);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8950121, 2000005, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8950121 AND itemid = 2000005);
-- Von Leon
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8840014, 2710033, 10000, 3, 3 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8840014 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8840014, 2000005, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8840014 AND itemid = 2000005);
-- Zakum
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8800002, 2000004, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8800002 AND itemid = 2000004);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8800002, 2710033, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8800002 AND itemid = 2710033);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8800002, 2512065, 8000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8800002 AND itemid = 2512065);
