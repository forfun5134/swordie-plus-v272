-- Familiar rank guarantees and monotone earned summon slots are separate from client quest projections.
CREATE TABLE IF NOT EXISTS heroic_familiar_progression (
    character_id INT NOT NULL PRIMARY KEY,
    rare_failures INT NOT NULL DEFAULT 0,
    epic_failures INT NOT NULL DEFAULT 0,
    unlocked_slots INT NOT NULL DEFAULT 1,
    summon_gauge INT NOT NULL DEFAULT 2000,
    gauge_day CHAR(10) NOT NULL,
    gauge_started_at BIGINT NOT NULL DEFAULT 0,
    gauge_rate INT NOT NULL DEFAULT 0,
    gauge_seen_at BIGINT NOT NULL DEFAULT 0,
    gauge_used_units BIGINT NOT NULL DEFAULT 0
) ENGINE=InnoDB;
SET @familiar_revision_sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='familiars' AND column_name='heroic_revision')=0,
    'ALTER TABLE familiars ADD COLUMN heroic_revision BIGINT NOT NULL DEFAULT 0', 'SET @familiar_migration_noop = 1');
PREPARE familiar_revision_statement FROM @familiar_revision_sql;
EXECUTE familiar_revision_statement;
DEALLOCATE PREPARE familiar_revision_statement;
SET @familiar_seen_sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='heroic_familiar_progression' AND column_name='gauge_seen_at')=0,
    'ALTER TABLE heroic_familiar_progression ADD COLUMN gauge_seen_at BIGINT NOT NULL DEFAULT 0', 'SET @familiar_migration_noop = 1');
PREPARE familiar_seen_statement FROM @familiar_seen_sql;
EXECUTE familiar_seen_statement;
DEALLOCATE PREPARE familiar_seen_statement;
SET @familiar_units_sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='heroic_familiar_progression' AND column_name='gauge_used_units')=0,
    'ALTER TABLE heroic_familiar_progression ADD COLUMN gauge_used_units BIGINT NOT NULL DEFAULT 0', 'SET @familiar_migration_noop = 1');
PREPARE familiar_units_statement FROM @familiar_units_sql;
EXECUTE familiar_units_statement;
DEALLOCATE PREPARE familiar_units_statement;
