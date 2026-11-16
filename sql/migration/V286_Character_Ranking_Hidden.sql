SET @character_hidden_sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='characters' AND column_name='rankinghidden')=0,
    'ALTER TABLE characters ADD COLUMN rankinghidden TINYINT(1) NOT NULL DEFAULT 0', 'SET @character_hidden_noop = 1');
PREPARE character_hidden_statement FROM @character_hidden_sql;
EXECUTE character_hidden_statement;
DEALLOCATE PREPARE character_hidden_statement;
