-- Per-run overrides of the burning-event settings (RunOverrideStore): a rule's value, a dialogue's lines or the summons
-- table, one row per run, scope and key. A run's rows are written by an admin and copied from another run; the run's
-- history is never deleted, so these rows stay with it. Times are UTC epoch milliseconds.
CREATE TABLE IF NOT EXISTS burning_event_run_overrides (
    run_id BIGINT NOT NULL,
    scope VARCHAR(16) CHARACTER SET ascii NOT NULL,
    item_key VARCHAR(64) CHARACTER SET ascii NOT NULL,
    value MEDIUMTEXT NOT NULL,
    updated_by VARCHAR(32) NOT NULL,
    updated_at_ms BIGINT NOT NULL,
    PRIMARY KEY (run_id, scope, item_key),
    CONSTRAINT burning_event_run_overrides_run FOREIGN KEY (run_id) REFERENCES burning_event_runs (id)
) ENGINE=InnoDB;
