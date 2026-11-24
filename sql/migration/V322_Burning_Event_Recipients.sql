-- When the server made each character, as UTC epoch milliseconds. Characters made before this column stay NULL: their
-- creation is unknown, so a burning event treats them as existing characters. Written once, at creation.
SET @character_created_sql = IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='characters' AND column_name='created_at_ms')=0,
    'ALTER TABLE characters ADD COLUMN created_at_ms BIGINT NULL', 'SET @character_created_noop = 1');
PREPARE character_created_statement FROM @character_created_sql;
EXECUTE character_created_statement;
DEALLOCATE PREPARE character_created_statement;

-- Every character a burning-event designation (burning_event_enrollments: one per run, login and track) has pointed
-- at, in order. A Hyper designation whose character was deleted is released and may point at a replacement; the
-- deleted character's row stays here with released_at_ms set, and the login's claims stay used.
CREATE TABLE IF NOT EXISTS burning_event_recipients (
    run_id BIGINT NOT NULL,
    user_id INT NOT NULL,
    track VARCHAR(24) CHARACTER SET ascii NOT NULL,
    seq INT NOT NULL,
    character_id INT NOT NULL,
    world_id INT NOT NULL,
    enrolled_level INT NOT NULL,
    enrolled_at_ms BIGINT NOT NULL,
    creation_evidence VARCHAR(16) CHARACTER SET ascii NOT NULL,
    character_created_at_ms BIGINT NULL,
    released_at_ms BIGINT NULL,
    release_reason VARCHAR(16) CHARACTER SET ascii NULL,
    PRIMARY KEY (run_id, user_id, track, seq),
    KEY burning_event_recipients_character (character_id),
    CONSTRAINT burning_event_recipients_enrollment FOREIGN KEY (run_id, user_id, track)
        REFERENCES burning_event_enrollments (run_id, user_id, track)
) ENGINE=InnoDB;
