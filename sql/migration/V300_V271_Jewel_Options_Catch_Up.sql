-- V293 for a v271.5 database an older v272 server already upgraded: at v271.5's V293 or V294 it ran only V295 and up,
-- so the items table never got the jewel column. A no-op where it's there.
SET @jewel_options_sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='items' AND column_name='jeweloptions')=0,
    'ALTER TABLE items ADD COLUMN jeweloptions varchar(42) NOT NULL DEFAULT ''''', 'SET @jewel_options_noop = 1');
PREPARE jewel_options_statement FROM @jewel_options_sql;
EXECUTE jewel_options_statement;
DEALLOCATE PREPARE jewel_options_statement;
