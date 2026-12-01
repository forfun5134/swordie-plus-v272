-- Miranda's Shop (NPC 9400952), opened by Miranda during the [Home] tutorial ([Home] Miranda's Shop, 64598): GMS 272.3
-- packet capture (2026-11-21) - one item, the Simple Wooden Clock (2671002) for 100,000 mesos. Skipped when the shop
-- already sells it, so re-running adds nothing.
INSERT INTO shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, itemperiod, tabindex, worldblock, potentialgrade, buylimit, quantity, maxperslot)
SELECT 9400952, 2671002, 100000, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM shopitems WHERE shopid = 9400952 AND itemid = 2671002);
