-- Stellar Detectives collect items (Litter, Mana Particles, Valuable Loot, Awesome Monster Loot, Strange Animal Fur):
-- still from any monster and only for characters on the quest, at 13% a kill as on GMS (V115 gave 30%).
UPDATE mob_drops SET chance = 1300 WHERE mobid = -1 AND chance = 3000 AND itemid IN (4034893, 4034894, 4034895, 4034897, 4034898);
