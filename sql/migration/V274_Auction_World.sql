-- Each auction listing belongs to one world, the world of the account that listed it, and only that world loads it.
SET @auction_world_sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='auction_items' AND column_name='worldid')=0,
    'ALTER TABLE auction_items ADD COLUMN worldid INT NULL', 'SET @auction_world_noop = 1');
PREPARE auction_world_statement FROM @auction_world_sql;
EXECUTE auction_world_statement;
DEALLOCATE PREPARE auction_world_statement;
UPDATE auction_items ai JOIN accounts a ON ai.accountid = a.id SET ai.worldid = a.worldid WHERE ai.worldid IS NULL;
