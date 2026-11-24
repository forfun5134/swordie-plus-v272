-- Burning-event runs a host schedules (BurningEventStore), apart from the server_events gifts of burns. Times are UTC
-- epoch milliseconds. Runs are never deleted: a cancelled or ended run keeps its participation history. No table here
-- refers to characters, accounts or users by foreign key, so deleting a character never removes what a login has
-- already used of a run.
CREATE TABLE IF NOT EXISTS burning_event_runs (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(60) NOT NULL,
    profile_id VARCHAR(64) CHARACTER SET ascii NOT NULL,
    starts_at_ms BIGINT NOT NULL,
    ends_at_ms BIGINT NOT NULL,
    claims_end_at_ms BIGINT NOT NULL,
    equipment_expires_at_ms BIGINT NOT NULL,
    ended_early_at_ms BIGINT NULL,
    cancelled_at_ms BIGINT NULL,
    quota_scope VARCHAR(16) CHARACTER SET ascii NOT NULL DEFAULT 'LOGIN',
    recorded_phase VARCHAR(12) CHARACTER SET ascii NOT NULL DEFAULT 'SCHEDULED',
    phase_recorded_at_ms BIGINT NOT NULL,
    revision BIGINT NOT NULL DEFAULT 0,
    created_by VARCHAR(32) NOT NULL DEFAULT '',
    created_at_ms BIGINT NOT NULL,
    updated_by VARCHAR(32) NOT NULL DEFAULT '',
    updated_at_ms BIGINT NOT NULL,
    KEY burning_event_runs_start (starts_at_ms)
) ENGINE=InnoDB;

-- The worlds a run is held in. No key to world_registry: a deleted world keeps its runs' history.
CREATE TABLE IF NOT EXISTS burning_event_run_worlds (
    run_id BIGINT NOT NULL,
    world_id INT NOT NULL,
    PRIMARY KEY (run_id, world_id),
    KEY burning_event_run_worlds_world (world_id),
    CONSTRAINT burning_event_run_worlds_run FOREIGN KEY (run_id) REFERENCES burning_event_runs (id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS burning_event_run_tracks (
    run_id BIGINT NOT NULL,
    track VARCHAR(24) CHARACTER SET ascii NOT NULL,
    PRIMARY KEY (run_id, track),
    CONSTRAINT burning_event_run_tracks_run FOREIGN KEY (run_id) REFERENCES burning_event_runs (id)
) ENGINE=InnoDB;

-- One participant per run, login (users.id, not the world's accounts.id) and track, across all the run's worlds. The
-- row stays when its character is deleted; state records what happened to it.
CREATE TABLE IF NOT EXISTS burning_event_enrollments (
    run_id BIGINT NOT NULL,
    user_id INT NOT NULL,
    track VARCHAR(24) CHARACTER SET ascii NOT NULL,
    character_id INT NOT NULL,
    world_id INT NOT NULL,
    enrolled_level INT NOT NULL,
    enrolled_at_ms BIGINT NOT NULL,
    creation_evidence VARCHAR(16) CHARACTER SET ascii NOT NULL,
    character_created_at_ms BIGINT NULL,
    state VARCHAR(16) CHARACTER SET ascii NOT NULL,
    state_changed_at_ms BIGINT NOT NULL,
    revision BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (run_id, user_id, track),
    KEY burning_event_enrollments_character (character_id),
    CONSTRAINT burning_event_enrollments_track FOREIGN KEY (run_id, track)
        REFERENCES burning_event_run_tracks (run_id, track)
) ENGINE=InnoDB;

-- The claim ledger: one row per run, login, track and claim (a milestone, a mission, a stage; a claim a character
-- may make again after being recreated names that character in its key). Written before the items are published.
CREATE TABLE IF NOT EXISTS burning_event_claims (
    run_id BIGINT NOT NULL,
    user_id INT NOT NULL,
    track VARCHAR(24) CHARACTER SET ascii NOT NULL,
    claim_key VARCHAR(64) CHARACTER SET ascii NOT NULL,
    character_id INT NOT NULL,
    world_id INT NOT NULL,
    state VARCHAR(16) CHARACTER SET ascii NOT NULL,
    created_at_ms BIGINT NOT NULL,
    applied_at_ms BIGINT NULL,
    receipt VARCHAR(255) NULL,
    PRIMARY KEY (run_id, user_id, track, claim_key),
    KEY burning_event_claims_character (character_id),
    CONSTRAINT burning_event_claims_track FOREIGN KEY (run_id, track)
        REFERENCES burning_event_run_tracks (run_id, track)
) ENGINE=InnoDB;
