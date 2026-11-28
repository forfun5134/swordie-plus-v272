-- Gollux's shops (Randolf, Lucia) and the Gollux fight use the Gollux Coin (4310288) and Gollux Penny (4310289), as on GMS.
-- The shops and the drops moved together, so what players earn is what the shops take. Prices and amounts stay as they were.
UPDATE shopitems SET tokenitemid = 4310288 WHERE tokenitemid = 4310097 AND shopid IN (9390122, 9390123, 9010037);
UPDATE shopitems SET tokenitemid = 4310289 WHERE tokenitemid = 4310098 AND shopid IN (9390122, 9390123, 9010037);
UPDATE mob_drops SET itemid = 4310288 WHERE itemid = 4310097 AND mobid IN (9390612, 9601459, 9601460, 9601461, 9601462);
UPDATE mob_drops SET itemid = 4310289 WHERE itemid = 4310098 AND mobid IN (9390610, 9390611, 9390612, 9390624, 9390625, 9390634, 9390637, 9390640, 9390643, 9601459, 9601460, 9601461, 9601462);
-- Coins and Pennies players already hold become the new ones, quantities kept.
UPDATE items SET itemid = 4310288 WHERE itemid = 4310097;
UPDATE items SET itemid = 4310289 WHERE itemid = 4310098;
