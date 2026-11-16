-- Leftover item rows on the Arcane River and Grandis monsters that GMS kills covered (26,591 kills of 27 monsters, killer under 30 levels above the monster).
-- Rows GMS never showed go: potions 2000036 and 2000037 at 1% (0 of about 118 and 113 expected) and Confusion Fragment at 0.1% (0 of about 12).
-- Twisted Time dropped on 0.08% of kills (the table had 0.5%). Only rows at the old chances on these monsters are touched; boss rows (V146) and edited rows stay.

-- 2000036 (8147003, 8641000, 8642005, 8642007)
DELETE FROM mob_drops WHERE mobid IN (8147003, 8641000, 8642005, 8642007) AND itemid = 2000036 AND chance = 100;

-- 2000037 (8641000, 8642005, 8642007)
DELETE FROM mob_drops WHERE mobid IN (8641000, 8642005, 8642007) AND itemid = 2000037 AND chance = 100;

-- 4021020 (8147003, 8641000, 8642005, 8642007)
DELETE FROM mob_drops WHERE mobid IN (8147003, 8641000, 8642005, 8642007) AND itemid = 4021020 AND chance = 10;

-- 4021031 (8147003, 8641000, 8642005, 8642007)
UPDATE mob_drops SET chance = 8 WHERE mobid IN (8147003, 8641000, 8642005, 8642007) AND itemid = 4021031 AND chance = 50;
