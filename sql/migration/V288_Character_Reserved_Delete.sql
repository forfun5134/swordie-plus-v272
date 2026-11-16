SET @character_reserved_delete_sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='characters' AND column_name='reserveddelete')=0,
    'ALTER TABLE characters ADD COLUMN reserveddelete BIGINT NULL', 'SET @character_reserved_delete_noop = 1');
PREPARE character_reserved_delete_statement FROM @character_reserved_delete_sql;
EXECUTE character_reserved_delete_statement;
DEALLOCATE PREPARE character_reserved_delete_statement;
