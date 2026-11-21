-- Swordie Plus: the Challenger Shop rows need the max-per-slot the client needs to enable Purchase. GMS sends
-- 1 / 100 / 999 / 9999 per item (2026-11-18 18:57 SHOP_OPEN); the first import left the column at 0.
UPDATE shopitems SET maxperslot = 1    WHERE shopid = 9063968 AND itemid IN (2433510, 2590010, 2644308);
UPDATE shopitems SET maxperslot = 9999 WHERE shopid = 9063968 AND itemid IN (2450163, 4009548, 2636656, 2710072, 2730046);
UPDATE shopitems SET maxperslot = 100  WHERE shopid = 9063968 AND itemid IN (2024164, 2024163, 2049717, 2048338, 2049624, 2710054);
UPDATE shopitems SET maxperslot = 999  WHERE shopid = 9063968 AND itemid IN (2048766, 2710073, 2637165, 2636759, 2636758, 2048794);
