-- The default runs a server has scheduled for itself (resources/data/burning-events/default-runs.tsv), so each is
-- scheduled once: a run an admin cancels or removes later is not scheduled again. run_id is null when the database
-- already had runs and the default was left out.
CREATE TABLE IF NOT EXISTS burning_event_default_runs (
    default_key VARCHAR(32) CHARACTER SET ascii NOT NULL PRIMARY KEY,
    run_id BIGINT NULL,
    recorded_at_ms BIGINT NOT NULL
) ENGINE=InnoDB;
