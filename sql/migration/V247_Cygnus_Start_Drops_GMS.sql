-- Cygnus Knights start (Lv 1-10), as GMS: the Quick Tinos of Combat Technique (36458) drop the Tino Feathers and Baroq
-- drops Ereve's Lost Treasure; the Training Tinos of Physical Training (36456) drop nothing.
DELETE FROM mob_drops WHERE mobid = 8645270 AND itemid = 4036882;
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8645286, 4036882, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8645286 AND itemid = 4036882);
INSERT INTO mob_drops (mobid, itemid, chance, minquant, maxquant) SELECT 8645271, 4036863, 10000, 1, 1 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM mob_drops WHERE mobid = 8645271 AND itemid = 4036863);
