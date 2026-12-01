-- Shine Pass progress per (run_id, account_id, world_id), shared by eligible characters of that account in
-- that world for a given run. No foreign keys: event ledgers outlive characters, accounts, and worlds.
CREATE TABLE IF NOT EXISTS burning_event_shine_pass (
    run_id BIGINT NOT NULL,
    account_id INT NOT NULL,
    world_id INT NOT NULL,
    started TINYINT(1) NOT NULL DEFAULT 0,
    max_level INT NOT NULL DEFAULT 0,
    premium_active TINYINT(1) NOT NULL DEFAULT 0,
    fashion_active TINYINT(1) NOT NULL DEFAULT 0,
    fashion_bought_date VARCHAR(16) NOT NULL DEFAULT '',
    normal_claimed_mask INT NOT NULL DEFAULT 0,
    premium_claimed_mask INT NOT NULL DEFAULT 0,
    complete_claimed_mask INT NOT NULL DEFAULT 0,
    fashion_claimed_mask INT NOT NULL DEFAULT 0,
    time_claimed_mask INT NOT NULL DEFAULT 0,
    accumulated_sec BIGINT NOT NULL DEFAULT 0,
    today_date VARCHAR(16) NOT NULL DEFAULT '',
    today_sec INT NOT NULL DEFAULT 0,
    updated_at_ms BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (run_id, account_id, world_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
