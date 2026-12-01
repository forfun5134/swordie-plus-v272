-- Burning Express progress per (run_id, account_id, world_id), shared by eligible characters of that account in
-- that world for a given run. No foreign keys: event ledgers outlive characters, accounts, and worlds.
CREATE TABLE IF NOT EXISTS burning_event_burning_express (
    run_id BIGINT NOT NULL,
    account_id INT NOT NULL,
    world_id INT NOT NULL,
    day INT NOT NULL DEFAULT 0,
    complete_date VARCHAR(16) NOT NULL DEFAULT '',
    kills_date VARCHAR(16) NOT NULL DEFAULT '',
    kills INT NOT NULL DEFAULT 0,
    pass_bought TINYINT(1) NOT NULL DEFAULT 0,
    general_claimed_mask INT NOT NULL DEFAULT 0,
    special_claimed_mask INT NOT NULL DEFAULT 0,
    updated_at_ms BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (run_id, account_id, world_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
