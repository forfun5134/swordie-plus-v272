-- A gift that holds a whole item (rolled stats, stars, potential): its row in items, with no inventory or storage; 0 means the gift is made from itemId and quantity
-- V175's way back (INSERT INTO first_enter_rewards SELECT * FROM first_enter_rewards_removed) no longer fits once this
-- column exists; name the columns instead:
-- INSERT INTO first_enter_rewards (id, accountId, charId, rewardType, itemId, quantity, descr, expireTime)
-- SELECT id, accountId, charId, rewardType, itemId, quantity, descr, expireTime FROM first_enter_rewards_removed;
ALTER TABLE first_enter_rewards ADD COLUMN storedItemId BIGINT NOT NULL DEFAULT 0;
