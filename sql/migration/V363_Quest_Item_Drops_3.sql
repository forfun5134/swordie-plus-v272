-- Each row is added only if missing.

-- Quest items that no monster dropped, so their quests couldn't be finished: nothing else gives them either (no
-- quest reward, shop or script). The monster comes from each quest's own text in Quest.wz (QuestInfo.img), which
-- names it. Same format and chance as V115/V151: quest items only drop for characters that have the quest; each
-- insert is skipped if the drop already exists.
-- 1562 [Lion King's Castle] A Frozen Heart - 10 Alliance Badges from the nearby Castle Golems
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8210005, 4037277, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8210005 AND itemid = 4037277);
-- 23916 [Edelstein] What's Under the Animal Costume? 2 - 20 Live Serpents from Serpents
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 1150002, 4032751, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 1150002 AND itemid = 4032751);
-- 36704 Little Priest's Request 1 - 10 Marauder Swords from Sloppy Marauders
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8645350, 4009487, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8645350 AND itemid = 4009487);
-- 36723 Maple World's Idol - the Essence Stone from the Wooden Masks of Perion
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 2230110, 4037219, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 2230110 AND itemid = 4037219);
-- 36824 [Ren] Bunny Steps - the Well-Chewed Necklace the Scheming Snipes stole
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8645380, 4037404, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8645380 AND itemid = 4037404);
-- 36931 The Giant Nependeaths Appear (Aran) - 3 Rapid Growth Accelerants; the v271 item of 21739's 4032324 (V115)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9300347, 4037299, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9300347 AND itemid = 4037299);
-- 36931: the Giant Nependeath that lives in the v271 Neglected Strolling Path (200060001, Map.wz life) is 9300378
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9300378, 4037299, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9300378 AND itemid = 4037299);
-- 67278 [Sia Astelle] Making Meteor Showers - Cosmic Remnants from Eta
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9602450, 4009587, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9602450 AND itemid = 4009587);
-- 67279 [Sia Astelle] Making a Meteor-ier Shower - Cosmic Starlight from Eta
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9602450, 4009588, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9602450 AND itemid = 4009588);
-- 67280 [Sia Astelle] Darkened Wishes - 20 Mortal Wishes from Fling
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9602454, 4037380, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9602454 AND itemid = 4037380);
-- Zero's Mirror World side quests (41xxx): the items V184 left out. Same method and chance as V184: the monster is
-- picked by the quest's dungeon (Etc.wz mirrorDungeonMap.img rooms, Map.wz life) and the item's name; where the name
-- doesn't settle it, by the order of the item and monster ids, which run in parallel in each dungeon.
-- 41009 Wrinkle Woes (Eastern Minar Forest): Herb Bunch - Birk, the dungeon's one monster without an item (ids in order)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 2600013, 4000916, 4000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 2600013 AND itemid = 4000916);
-- 41054 Cold Desert Nights 2 (Outside East Entrance of Ariant): Lizard's Earmuffs - Ear Plug Plead (V184 added the Scarf)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 2600107, 4000934, 4000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 2600107 AND itemid = 4000934);
-- 41066 The Queen's Accessories (Pyramid): Anubis's Collar - Anubis
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 2600121, 4000946, 4000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 2600121 AND itemid = 4000946);
-- 41066: Cobra Crown - Pharaoh Mummy
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 2600120, 4000948, 4000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 2600120 AND itemid = 4000948);
-- 41105 Fresh Eggs (Gold Beach): Seashell Octopus Ink - Seashell Octopus Slime (V184 added the Octopus Ink)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 2600221, 4000974, 4000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 2600221 AND itemid = 4000974);
-- 41150 Gathering Training Equipment: Wooden Voodoo Doll - Wooden Target Dummy (V184 added the Straw one)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 2600301, 4009001, 4000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 2600301 AND itemid = 4009001);
-- 41216 Allen, Father of Robots: Filament Lightbulb - AF Android (ids in order; V184 added the Android Parts)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 2600423, 4009050, 4000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 2600423 AND itemid = 4009050);
-- 41300 Patricia's Flat Stomach: Soft Cottons - Brown Teddy and Pink Teddy (ids in order)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 2600600, 4009079, 4000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 2600600 AND itemid = 4009079);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 2600601, 4009079, 4000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 2600601 AND itemid = 4009079);
-- 41312 Tools for the Magic Show: Shackled Paw - Master Death Teddy (ids in order; V184 added the Colorful Hat)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 2600615, 4009092, 4000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 2600615 AND itemid = 4009092);
-- More quests whose item had no source, with the monster from the quest's own data (7500, as above).
-- 36822 [Ren] Preparing for Winter - 5 Valloran Herbs: the Mountain Herbs (8645378), the only life of the map the quest names (410004104)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8645378, 4037400, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8645378 AND itemid = 4037400);
-- 67282 [Sia Astelle] Finding Something Rare - 5 Laloong Horns from the Laloongs it has you hunt
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 2400005, 4037392, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 2400005 AND itemid = 4037392);
-- 68550 [Sengoku Warriors] Tailing Haruaki - 30 Suspicious Fox Tails "from the area around Momijigaoka": the Oda Scouts of Near Momijigaoka (807010004)
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9421511, 4037459, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9421511 AND itemid = 4037459);
-- Mo Xuan's opening quests: the quest text names the monster and the map (7500, as above).
-- 65931 Beasts on Parade (Mo Xuan) - 10 Old Planks from the Stump Spooks of 875001106, as the quest says
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9601656, 4036713, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9601656 AND itemid = 4036713);
-- 65933 Collapsed Lindaer (Mo Xuan) - 10 Mosha Feathers from the Moshas of 875001101
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9601655, 4036712, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9601655 AND itemid = 4036712);
-- 65941 A Steep Welcome (Mo Xuan) - 10 Old Planks (this quest's own item) from the Stump Spooks of 875000101
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9601656, 4036721, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9601656 AND itemid = 4036721);
