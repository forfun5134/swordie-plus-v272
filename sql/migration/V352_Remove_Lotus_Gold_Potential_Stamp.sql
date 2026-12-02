-- Gold Potential Stamp (2049517) is defunct on GMS 272 (Item.wz desc: "This item is no longer in use"), so Lotus no longer drops it.
DELETE FROM mob_drops WHERE itemid = 2049517 AND mobid IN (8950102, 8881153, 8881203);
