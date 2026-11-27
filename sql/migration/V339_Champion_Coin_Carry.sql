-- Champion Coins left at the month's end stay usable until the 7th of the next month: how many (carry_coins) and
-- the month they are usable in (carry_month, yyyy-MM), on the account's own row.
ALTER TABLE champion_raid
    ADD COLUMN carry_coins INT NOT NULL DEFAULT 0,
    ADD COLUMN carry_month VARCHAR(7) NULL;
