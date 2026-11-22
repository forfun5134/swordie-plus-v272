-- The Collector's elixirs (shop 9001212), sold once [Collector's Request] Hero's Potion (102016) is completed on a
-- character of the same world, to level 200+ characters (resources/data/shop-quest-unlocks.tsv). Prices per
-- maplestorywiki.net; 300 per slot as Item.wz slotMax.
insert into shopitems (shopid, itemid, price, tokenitemid, tokenprice, pointquestid, pointprice, starcoin, questexid, questexkey, questexvalue, itemperiod, levellimited, showlevmin, showlevmax, questid, sellstart, sellend, tabindex, worldblock, potentialgrade, buylimit, quantity, unitprice, maxperslot, discountperc) values
(9001212, 2024234, 2000000, 0, 0, 0, 0, 0, 0, '', 0, 0, 0, 0, 0, 0, NULL, NULL, 0, 0, 0, 2000000000, 1, 0, 300, 0),
(9001212, 2024235, 2000000, 0, 0, 0, 0, 0, 0, '', 0, 0, 0, 0, 0, 0, NULL, NULL, 0, 0, 0, 2000000000, 1, 0, 300, 0),
(9001212, 2024290, 20000000, 0, 0, 0, 0, 0, 0, '', 0, 0, 0, 0, 0, 0, NULL, NULL, 0, 0, 0, 2000000000, 1, 0, 300, 0),
(9001212, 2024304, 5000000, 0, 0, 0, 0, 0, 0, '', 0, 0, 0, 0, 0, 0, NULL, NULL, 0, 0, 0, 2000000000, 1, 0, 300, 0);
