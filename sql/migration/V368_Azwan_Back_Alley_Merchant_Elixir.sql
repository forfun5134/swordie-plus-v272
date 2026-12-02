-- The False Elixir 2 (1578): the Back Alley Merchant in Ariant Market Back Alley drops the quest elixir.
-- Use the project's standard 75% chance for quest item drops.
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant)
SELECT 8870205, 4037278, 7500, 1, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8870205 AND itemid = 4037278);
