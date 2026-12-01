-- 9412 Hughes Needs the Eraser (and 9414, 9416, which need it too): the Mushmom Eraser (4001039) was the one eraser
-- nothing gave. V115 gave its five siblings to the monsters they're named after (Stump, Lupin, Wraith, Slime, Octopus
-- Eraser); this one goes to Mushmom (6130101), the field boss the server spawns (FieldConstants). Same chance.
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 6130101, 4001039, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 6130101 AND itemid = 4001039);
