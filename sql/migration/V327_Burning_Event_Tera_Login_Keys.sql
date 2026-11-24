-- Tera Blink's items are the login's once per run, like its claims: a Hyper designee made after the first one was
-- deleted runs the missions again for their EXP, and finds the start items and mission rewards already given. These
-- keys find a login's rows of a run's mission, whichever character wrote them. Each is added only where it is missing,
-- as V1001's column is.
SET @tera_missions_login_sql = IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='burning_event_tera_missions' AND index_name='burning_event_tera_missions_login')=0,
    'ALTER TABLE burning_event_tera_missions ADD KEY burning_event_tera_missions_login (run_id, user_id, mission)', 'SET @tera_missions_login_noop = 1');
PREPARE tera_missions_login_statement FROM @tera_missions_login_sql;
EXECUTE tera_missions_login_statement;
DEALLOCATE PREPARE tera_missions_login_statement;

SET @tera_grants_login_sql = IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='burning_event_tera_grants' AND index_name='burning_event_tera_grants_login')=0,
    'ALTER TABLE burning_event_tera_grants ADD KEY burning_event_tera_grants_login (run_id, user_id, mission)', 'SET @tera_grants_login_noop = 1');
PREPARE tera_grants_login_statement FROM @tera_grants_login_sql;
EXECUTE tera_grants_login_statement;
DEALLOCATE PREPARE tera_grants_login_statement;
