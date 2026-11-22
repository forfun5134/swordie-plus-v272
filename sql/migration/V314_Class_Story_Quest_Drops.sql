-- Class story items no monster dropped, so their quests could not be finished. Each source is the monster the quest's
-- own text (QuestInfo) names, the item's capture data (Item.wz Consume/0227.img mob and create), the v232 drop table, or
-- the official wiki, as noted per row. Quest-only items drop at 7500 and only for characters on the quest; ordinary
-- loot uses the 4000 of its Mirror World siblings, or the 2500 of the v232 drop table where that has the row. Each row
-- is skipped if it already exists.

-- Zero, Mirror World (each pairs with a sibling item that already dropped)
-- 41054 Cold Desert Nights 2: Lizard's Earmuffs from Ear Plug Plead (v232 row).
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 2600107, 4000934, 2500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 2600107 AND itemid = 4000934);
-- 41066 The Queen's Accessories: Anubis's Collar from Anubis (v232 row).
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 2600121, 4000946, 2500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 2600121 AND itemid = 4000946);
-- 41105 Fresh Eggs: Seashell Octopus Ink from Seashell Octopus Slime.
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 2600221, 4000974, 4000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 2600221 AND itemid = 4000974);
-- 41150 Gathering Training Equipment: Wooden Voodoo Doll from Wooden Target Dummy (the Straw one comes from Straw
-- Target Dummy).
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 2600301, 4009001, 4000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 2600301 AND itemid = 4009001);
-- 41302 Wrapping up the Panda Teddy: the Paper Toy Box's capture target is Panda Teddy (Item.wz mob 2600602, create
-- 4033865). The server has no capture handler, so Panda Teddy drops the Boxed Teddy Bear instead.
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 2600602, 4033865, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 2600602 AND itemid = 4033865);
-- 40601 Tower of the Past: the Empty Bottle's capture target is the Time Cube (Item.wz mob 9300795, create 4033911).
-- zero6Chap120 places exactly 14 cubes for the 14 bottles, so each one drops a Bottled Time.
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9300795, 4033911, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9300795 AND itemid = 4033911);

-- Illium: 36704 Little Priest's Request 1, Marauder Sword from Sloppy Marauder in Borderlands 1 (QuestInfo).
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8645350, 4009487, 4000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8645350 AND itemid = 4009487);

-- Mo Xuan: 65931 Beasts on Parade, Old Plank from Stump Spook; 65933 Collapsed Lindaer, Mosha Feather from Grumpy
-- Mosha in Riverside 2 (QuestInfo).
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9601656, 4036713, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9601656 AND itemid = 4036713);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9601655, 4036712, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9601655 AND itemid = 4036712);

-- Sia Astelle (QuestInfo): 67278 and 67279, Cosmic Remnant and Cosmic Starlight from Eta (Twinkling Valley 2);
-- 67280 Darkened Wishes, Mortal Wish from Fling (Star Forest 2); 67282 Finding Something Rare, Laloong Horn from Laloong.
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9602450, 4009587, 4000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9602450 AND itemid = 4009587);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9602450, 4009588, 4000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9602450 AND itemid = 4009588);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9602454, 4037380, 4000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9602454 AND itemid = 4037380);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 2400005, 4037392, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 2400005 AND itemid = 4037392);

-- Ren: 36824 Bunny Steps, Well-Chewed Necklace from Scheming Snipe (QuestInfo).
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8645380, 4037404, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8645380 AND itemid = 4037404);

-- Angelic Buster: 36736 Sacred Stone Reclamation, West Sanctum Sacred Stone from a Nefarious Monk Apprentice (official
-- wiki). The quest's own scene map has no script, so the apprentices of Suspicious Hideout Interior 2 drop it.
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 2400008, 4037220, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 2400008 AND itemid = 4037220);

-- Luminous: 25637 Little Crystal Factories, Crystal Fragment from the Cursed Temple's Taurospears (official wiki).
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 7130101, 4033337, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 7130101 AND itemid = 4033337);

-- Edelstein: 23916 What's Under the Animal Costume? 2, Live Serpent from Serpent on Serpent Path (official wiki).
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 1150002, 4032751, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 1150002 AND itemid = 4032751);
