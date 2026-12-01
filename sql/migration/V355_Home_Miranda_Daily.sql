-- Miranda's Shop (NPC 9400952) after the [Home] tutorial (MapleStory Wiki, Miranda's Shop): one furnishing a day
-- for mesos (MirandaShop picks the day's; the Simple Wooden Clock row is V354's) and the furnishing samples for Home
-- Coin (4310273). Each row is skipped when the shop already sells it, so re-running adds nothing.
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 9400952, 2672025, 500000, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 9400952 AND itemid = 2672025);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 9400952, 2672057, 350000, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 9400952 AND itemid = 2672057);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 9400952, 2671033, 250000, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 9400952 AND itemid = 2671033);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 9400952, 2671034, 250000, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 9400952 AND itemid = 2671034);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 9400952, 2671035, 250000, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 9400952 AND itemid = 2671035);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 9400952, 2671036, 650000, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 9400952 AND itemid = 2671036);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 9400952, 2671037, 500000, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 9400952 AND itemid = 2671037);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 9400952, 2633743, 0, 4310273, 10, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 9400952 AND itemid = 2633743);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 9400952, 2633744, 0, 4310273, 20, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 9400952 AND itemid = 2633744);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 9400952, 2633746, 0, 4310273, 10, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 9400952 AND itemid = 2633746);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 9400952, 2633747, 0, 4310273, 20, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 9400952 AND itemid = 2633747);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 9400952, 2633749, 0, 4310273, 10, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 9400952 AND itemid = 2633749);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 9400952, 2633750, 0, 4310273, 20, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 9400952 AND itemid = 2633750);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 9400952, 2633752, 0, 4310273, 10, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 9400952 AND itemid = 2633752);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 9400952, 2633753, 0, 4310273, 20, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 9400952 AND itemid = 2633753);
