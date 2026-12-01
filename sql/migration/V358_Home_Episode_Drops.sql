-- The [Home] story episodes' monster items (HomeEpisodes.java). Which monsters drop them is from the community
-- Housing Info Sheet (it names the items and monsters, not IDs: the item IDs are String.wz's Home-era ones, the
-- Makeup Kit the same mobs' V89 Kerning Tower one). GMS's rates aren't known: 7500 as V89's quest items. They drop
-- only for characters on that episode (Char.wantsQuestDrop). Each insert is skipped if the drop already exists.
-- Killer Cosmetics | Super Expensive Makeup Kit (500764 [Home] Town Meeting)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 4310011, 4036536, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 4310011 AND itemid = 4036536);
-- Deadly Dressing Table | Super Expensive Makeup Kit (500764 [Home] Town Meeting)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 4310012, 4036536, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 4310012 AND itemid = 4036536);
-- [*] Killer Cosmetics | Super Expensive Makeup Kit (500764 [Home] Town Meeting)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 4310025, 4036536, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 4310025 AND itemid = 4036536);
-- Hunterizer Red | Severed Antenna (500765 [Home] The Postcard)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8250005, 4036537, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8250005 AND itemid = 4036537);
-- Hunterizer Blue | Severed Antenna (500765 [Home] The Postcard)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8250006, 4036537, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8250006 AND itemid = 4036537);
-- Hector | El Nath Mountain Ice (501024 [Home] Unquenched Thirst)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 5130104, 4036671, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 5130104 AND itemid = 4036671);
-- White Fang | El Nath Mountain Ice (501024 [Home] Unquenched Thirst)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 5140000, 4036671, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 5140000 AND itemid = 4036671);
