SET @character_rename_sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='characters' AND column_name='lastrename')=0,
    'ALTER TABLE characters ADD COLUMN lastrename BIGINT NULL', 'SET @character_rename_noop = 1');
PREPARE character_rename_statement FROM @character_rename_sql;
EXECUTE character_rename_statement;
DEALLOCATE PREPARE character_rename_statement;
