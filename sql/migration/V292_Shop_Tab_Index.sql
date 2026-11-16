-- Shop items with tab index 0 sit in a tab the client shows with no name, beside the shop's named tabs. Each row
-- moves to the tab its shop already names, or to its item type's tab (1 Equipment, 2 Use, 3 Set-up, 4 Etc).

-- 9110100 Tatsu (Ninja Castle): weapons beside the throwing star in Equipment
UPDATE shopitems SET tabindex = 1 WHERE shopid = 9110100 AND tabindex = 0;

-- 9031015 Angelica: the rest of her alchemy recipes beside the first ones
UPDATE shopitems SET tabindex = 1 WHERE shopid = 9031015 AND tabindex = 0;

-- Potion shops whose one Etc row already sits in Use
UPDATE shopitems SET tabindex = 2
WHERE shopid IN (1091002, 2030009, 2040051, 2041006, 2142000, 2190002, 2211000) AND tabindex = 0;

-- 9330469: every row one tab too low (equipment in 0, use in 1, set-up in 2)
UPDATE shopitems SET tabindex = 3 WHERE shopid = 9330469 AND tabindex = 2 AND itemid DIV 1000000 = 3;
UPDATE shopitems SET tabindex = 2 WHERE shopid = 9330469 AND tabindex = 1 AND itemid DIV 1000000 = 2;
UPDATE shopitems SET tabindex = 1 WHERE shopid = 9330469 AND tabindex = 0 AND itemid DIV 1000000 = 1;

-- 1540894 and 9076002: each row to its item type's tab
UPDATE shopitems SET tabindex = itemid DIV 1000000
WHERE shopid IN (1540894, 9076002) AND tabindex = 0 AND itemid DIV 1000000 BETWEEN 1 AND 4;
