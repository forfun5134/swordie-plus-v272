-- The Wooden Vending Machine (Home furniture 2672004, info/type shop_2672004) sells the MapleStory Wiki's General
-- Store List (Home: Wooden Vending Machine - General Store List) at its prices (the arrows come singly at 1 meso and
-- as 2,000 for 1,400). Shops list by item id. Each insert is skipped when the shop already
-- sells the item at that quantity, so re-running adds nothing.
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 2672004, 2120000, 30, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 2672004 AND itemid = 2120000 AND quantity = 1);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 2672004, 2020012, 4500, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 2672004 AND itemid = 2020012 AND quantity = 1);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 2672004, 2020013, 5600, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 2672004 AND itemid = 2020013 AND quantity = 1);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 2672004, 2020014, 8100, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 2672004 AND itemid = 2020014 AND quantity = 1);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 2672004, 2020015, 10200, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 2672004 AND itemid = 2020015 AND quantity = 1);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 2672004, 2002000, 500, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 2672004 AND itemid = 2002000 AND quantity = 1);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 2672004, 2002001, 400, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 2672004 AND itemid = 2002001 AND quantity = 1);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 2672004, 2002002, 500, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 2672004 AND itemid = 2002002 AND quantity = 1);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 2672004, 2002004, 500, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 2672004 AND itemid = 2002004 AND quantity = 1);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 2672004, 2002005, 500, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 2672004 AND itemid = 2002005 AND quantity = 1);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 2672004, 2060000, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 2672004 AND itemid = 2060000 AND quantity = 1);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 2672004, 2061000, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 2672004 AND itemid = 2061000 AND quantity = 1);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 2672004, 2060000, 1400, 0, 0, 0, 0, 0, 0, 0, 0, 0, 2000, 2000 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 2672004 AND itemid = 2060000 AND quantity = 2000);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 2672004, 2061000, 1400, 0, 0, 0, 0, 0, 0, 0, 0, 0, 2000, 2000 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 2672004 AND itemid = 2061000 AND quantity = 2000);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 2672004, 2050000, 200, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 2672004 AND itemid = 2050000 AND quantity = 1);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 2672004, 2050001, 200, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 2672004 AND itemid = 2050001 AND quantity = 1);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 2672004, 2050002, 300, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 2672004 AND itemid = 2050002 AND quantity = 1);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 2672004, 2432805, 50000, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 2672004 AND itemid = 2432805 AND quantity = 1);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 2672004, 2070000, 500, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 2672004 AND itemid = 2070000 AND quantity = 1);
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 2672004, 2330000, 600, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 100 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 2672004 AND itemid = 2330000 AND quantity = 1);
