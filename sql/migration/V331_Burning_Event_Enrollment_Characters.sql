-- A run's burn limit can give one login several characters in an event (burn.limit_scope ACCOUNT_WORLD: up to
-- burn.max_characters per account and world), so an enrollment is a place per run, login, event and character. The
-- recipient history keeps one sequence per run, login and event, and lists characters a place has since left, so it
-- no longer refers to an enrollment row. Claims keep their key.
SET @recipients_key_sql = IF((SELECT COUNT(*) FROM information_schema.referential_constraints WHERE constraint_schema=DATABASE() AND table_name='burning_event_recipients' AND constraint_name='burning_event_recipients_enrollment')=1,
    'ALTER TABLE burning_event_recipients DROP FOREIGN KEY burning_event_recipients_enrollment', 'SET @recipients_key_noop = 1');
PREPARE recipients_key_statement FROM @recipients_key_sql;
EXECUTE recipients_key_statement;
DEALLOCATE PREPARE recipients_key_statement;

SET @enrollment_key_sql = IF((SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name='burning_event_enrollments')=1
    AND (SELECT COUNT(*) FROM information_schema.key_column_usage WHERE table_schema=DATABASE() AND table_name='burning_event_enrollments' AND constraint_name='PRIMARY' AND column_name='character_id')=0,
    'ALTER TABLE burning_event_enrollments DROP PRIMARY KEY, ADD PRIMARY KEY (run_id, user_id, track, character_id)', 'SET @enrollment_key_noop = 1');
PREPARE enrollment_key_statement FROM @enrollment_key_sql;
EXECUTE enrollment_key_statement;
DEALLOCATE PREPARE enrollment_key_statement;
