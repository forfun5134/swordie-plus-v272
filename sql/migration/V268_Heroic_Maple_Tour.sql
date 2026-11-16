-- Account-wide free clear reservations, completed wages and payout audit.
CREATE TABLE IF NOT EXISTS heroic_tour_accounts (
    user_id INT NOT NULL PRIMARY KEY
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS heroic_tour_runs (
    run_id CHAR(36) NOT NULL PRIMARY KEY,
    user_id INT NOT NULL, world_id INT NOT NULL, character_id INT NOT NULL,
    dungeon_id INT NOT NULL, period CHAR(10) NOT NULL,
    stage INT NOT NULL DEFAULT 0, status VARCHAR(12) NOT NULL,
    started_at BIGINT NOT NULL, expires_at BIGINT NOT NULL,
    cleared_at BIGINT NULL, clear_level INT NULL, meso_rate INT NULL,
    amount BIGINT NOT NULL DEFAULT 0, matures_at BIGINT NULL, paid_at BIGINT NULL,
    KEY tour_daily(user_id,period,status), KEY tour_unpaid(user_id,character_id,paid_at,status)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS heroic_tour_payouts (
    request_id CHAR(36) NOT NULL PRIMARY KEY, user_id INT NOT NULL, character_id INT NOT NULL,
    paid_at BIGINT NOT NULL, amount BIGINT NOT NULL, forfeited BIGINT NOT NULL
) ENGINE=InnoDB;
