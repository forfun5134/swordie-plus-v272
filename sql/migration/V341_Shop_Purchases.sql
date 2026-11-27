-- NPC shop rows with a stock (shopitems.buylimit): how many of each row (by item id) a character bought at a shop on
-- the reset day in day. The shop shows and sells them the listed stock less this; a purchase on a later day counts
-- from 0 again.
CREATE TABLE IF NOT EXISTS shop_purchases (
    charid INT NOT NULL,
    shopid INT NOT NULL,
    itemid INT NOT NULL,
    bought BIGINT NOT NULL DEFAULT 0,
    day DATE NOT NULL,
    PRIMARY KEY (charid, shopid, itemid),
    CONSTRAINT shop_purchases_ibfk_1 FOREIGN KEY (charid) REFERENCES characters (id) ON DELETE CASCADE
);
