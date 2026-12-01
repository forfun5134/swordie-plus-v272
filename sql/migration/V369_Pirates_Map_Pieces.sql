-- 3814 Pirate's Map: 6 Pieces of the Pirate Map (4001118), which nothing gave. GMS's quest page: "Obtain 6 Piece of
-- the Pirate Maps from Lord Pirate's Devoted Kru or Lord Pirate's Devoted Captain"
-- (https://maplestorywiki.net/w/Quests/44/Pirate's_Map). They're 9300117 / 9300118 of the Lord Pirate party quest
-- (925100202, 925100302). The server's standard quest drop chance; quest items only drop while the quest is active.
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9300117, 4001118, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9300117 AND itemid = 4001118);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 9300118, 4001118, 7500, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 9300118 AND itemid = 4001118);
