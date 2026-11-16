-- Transfer from 271.5: checks a 271.5 database and the v272 database, and with @go set empties the v272 one for the
-- copy. It never changes the 271.5 database. Steps: docs/transfer-from-271.html.
--   check:  mysql -u root -p -t -e "source sql/transfer/from-271.sql"
--   empty:  mysql -u root -p -t -e "SET @go='swordie271'; source sql/transfer/from-271.sql"
-- Other database names: put SET @from='...', @to='...'; before the source.

SET @from = COALESCE(@from, 'swordie271');
SET @to = COALESCE(@to, 'swordie272');
SET @src = CONCAT('`', REPLACE(@from, '`', '``'), '`');
SET @dst = CONCAT('`', REPLACE(@to, '`', '``'), '`');

SET @stop = CASE
    WHEN @from = @to THEN '@from and @to name the same database'
    WHEN (SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = @from
          AND TABLE_NAME IN ('migration_history', 'users', 'accounts', 'characters')) < 4
        THEN CONCAT('No 271.5 database called ', @from, ': put SET @from=''its name''; before the source')
    WHEN @go IS NOT NULL AND @go <> @from THEN CONCAT('@go is ', @go, ', not the 271.5 database ', @from)
    END;
SELECT @stop AS `STOP` FROM DUAL WHERE @stop IS NOT NULL;
SET @sql = IF(@stop IS NULL, 'DO 0', 'SELECT * FROM information_schema.`STOP: nothing was changed`');
PREPARE transfer_step FROM @sql;
EXECUTE transfer_step;
DEALLOCATE PREPARE transfer_step;

SET @sql = CONCAT('SELECT (SELECT MAX(version) FROM ', @src, '.migration_history), (SELECT COUNT(*) FROM ', @src,
    '.users), (SELECT COUNT(*) FROM ', @src, '.accounts), (SELECT COUNT(*) FROM ', @src,
    '.characters) INTO @from_version, @from_users, @from_accounts, @from_characters');
PREPARE transfer_step FROM @sql;
EXECUTE transfer_step;
DEALLOCATE PREPARE transfer_step;

SET @to_exists = (SELECT COUNT(*) FROM information_schema.SCHEMATA WHERE SCHEMA_NAME = @to);
SET @to_has_players = (SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = @to
    AND TABLE_NAME IN ('users', 'characters')) = 2;
SET @sql = IF(@to_has_players, CONCAT('SELECT (SELECT COUNT(*) FROM ', @dst, '.characters), (SELECT COUNT(*) FROM ', @dst,
    '.users WHERE name <> ''admin'') INTO @to_characters, @to_users'), 'SELECT 0, 0 INTO @to_characters, @to_users');
PREPARE transfer_step FROM @sql;
EXECUTE transfer_step;
DEALLOCATE PREPARE transfer_step;
SET @to_tables = (SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = @to);
SET @connected = (SELECT GROUP_CONCAT(DISTINCT DB) FROM information_schema.PROCESSLIST
    WHERE DB IN (@from, @to) AND ID <> CONNECTION_ID());

SELECT @from AS `271.5 database`, @from_version AS `migration`, @from_users AS `users`,
    @from_accounts AS `accounts`, @from_characters AS `characters`;
SELECT @to AS `v272 database`, IF(@to_exists, 'yes', 'no, it gets made') AS `exists`, @to_tables AS `tables`,
    @to_users AS `users besides admin`, @to_characters AS `characters`;

SET @stop = CASE
    WHEN @to_characters > 0 OR @to_users > 0
        THEN CONCAT(@to, ' already has players. The transfer only goes into an empty v272 database')
    WHEN @connected IS NOT NULL
        THEN CONCAT('Something is still connected to ', @connected, '. Stop both servers and close other MySQL windows')
    END;
SELECT @stop AS `STOP` FROM DUAL WHERE @stop IS NOT NULL;
SET @sql = IF(@stop IS NULL, 'DO 0', 'SELECT * FROM information_schema.`STOP: nothing was changed`');
PREPARE transfer_step FROM @sql;
EXECUTE transfer_step;
DEALLOCATE PREPARE transfer_step;

SET @sql = IF(@go IS NULL, 'DO 0', CONCAT('DROP DATABASE IF EXISTS ', @dst));
PREPARE transfer_step FROM @sql;
EXECUTE transfer_step;
DEALLOCATE PREPARE transfer_step;
SET @sql = IF(@go IS NULL, 'DO 0', CONCAT('CREATE DATABASE ', @dst, ' CHARACTER SET utf8mb4'));
PREPARE transfer_step FROM @sql;
EXECUTE transfer_step;
DEALLOCATE PREPARE transfer_step;

SELECT IF(@go IS NULL,
    CONCAT('Ready. Nothing was changed. Back up and copy ', @from, ', then run this again with SET @go=''', @from,
        '''; to empty ', @to, ' for the copy.'),
    CONCAT(@to, ' is empty now. Load the copy of ', @from, ' into it, then start v272.')) AS `What happens`;
