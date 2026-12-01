-- Lethe's Quills for Neville's secondary weapon shop (9072100), which had none. The four store Quills by the v272
-- Character.wz (redumped 2026-11-30): Meridies (1726000, level 10), Vespera (1726001, 30), Crepusculum (1726002, 60)
-- and Nox (1726003, 100); 1726010/1726011 are the job advancement copies. GMS's shop prices aren't captured: these are
-- the prices Neville asks for every other class's four tiers (3000, 80000, 330000, 580000).
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, starcoin, questexid,
    questexkey, questexvalue, itemperiod, levellimited, showlevmin, showlevmax, questid, tabindex, worldblock,
    potentialgrade, buylimit, quantity, unitprice, maxperslot, discountperc)
SELECT 9072100, n.itemid, n.price, 0, 0, 0, 0, 0, 0, '', 0, 0, 0, 0, 0, 0, 0, 0, 0, 100, 1, 0, 1, 0 FROM (
    SELECT 1726000 AS itemid, 3000 AS price
    UNION ALL SELECT 1726001 AS itemid, 80000 AS price
    UNION ALL SELECT 1726002 AS itemid, 330000 AS price
    UNION ALL SELECT 1726003 AS itemid, 580000 AS price
) n
WHERE NOT EXISTS (SELECT 1 FROM shopitems s WHERE s.shopid = 9072100 AND s.itemid = n.itemid);
