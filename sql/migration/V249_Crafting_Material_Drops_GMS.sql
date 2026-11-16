-- Crafting materials on ordinary monsters at the rates GMS kills showed (about 27,000 kills of 66 monsters, plus 18,000 kills of the
-- monsters that carry Mana Crystal and Spell Essence rows). Mineral and jewel ores never dropped (0 of roughly 3,600 expected), so the old
-- table's rows go. Only rows at the old table's chances are touched; boss table rows (V146) and edited rows stay.
-- Mana Crystal dropped on 1.2% of kills (the table had 75%), Basic/Fine/Grand Spell Essence on 0.51%/0.23%/0.06% (the table had 1%).
DELETE FROM mob_drops WHERE itemid IN (4010000, 4010001, 4010002, 4010003, 4010004, 4010005, 4010006, 4010007, 4011004, 4020000, 4020004, 4020005, 4020006, 4020007, 4020008, 4021040) AND chance = 7500;
DELETE FROM mob_drops WHERE itemid = 4020013 AND chance = 100;
UPDATE mob_drops SET chance = 123 WHERE itemid = 4021032 AND chance = 7500;
UPDATE mob_drops SET chance = 51 WHERE itemid = 4021033 AND chance = 100;
UPDATE mob_drops SET chance = 23 WHERE itemid = 4021034 AND chance = 100;
UPDATE mob_drops SET chance = 6 WHERE itemid = 4021035 AND chance = 100;
