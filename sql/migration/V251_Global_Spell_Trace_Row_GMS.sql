-- Global rows that gave every monster an extra drop GMS monsters don't have: Spell Trace 4001832 (0.5%, 5-40; ordinary
-- monsters drop the 4000999 Spell Trace instead, see SpellTraceDrops) and Nebulite Box 2430692 (0.5%).
DELETE FROM mob_drops WHERE mobid = -1 AND itemid = 4001832 AND chance = 500;
DELETE FROM mob_drops WHERE mobid = -1 AND itemid = 2430692 AND chance = 50;
