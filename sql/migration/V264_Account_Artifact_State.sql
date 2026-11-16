CREATE TABLE IF NOT EXISTS heroic_artifact_state (
    account_id INT PRIMARY KEY,
    world_id INT NOT NULL,
    revision BIGINT NOT NULL DEFAULT 0,
    level INT NOT NULL DEFAULT 1,
    exp INT NOT NULL DEFAULT 0,
    points INT NOT NULL DEFAULT 0,
    week_key CHAR(10) NOT NULL,
    attendance_day CHAR(10) NOT NULL DEFAULT '',
    attendance INT NOT NULL DEFAULT 0,
    mob_count INT NOT NULL DEFAULT 0
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS heroic_artifact_crystals (
    account_id INT NOT NULL,
    crystal_id INT NOT NULL,
    level INT NOT NULL,
    skill1 INT NOT NULL,
    skill2 INT NOT NULL,
    skill3 INT NOT NULL,
    expires_at BIGINT NOT NULL,
    PRIMARY KEY(account_id,crystal_id),
    FOREIGN KEY(account_id) REFERENCES heroic_artifact_state(account_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS heroic_artifact_progress (
    account_id INT NOT NULL,
    period_key VARCHAR(16) NOT NULL,
    kind VARCHAR(32) NOT NULL,
    progress_key VARCHAR(100) NOT NULL,
    value INT NOT NULL,
    PRIMARY KEY(account_id,period_key,kind,progress_key),
    FOREIGN KEY(account_id) REFERENCES heroic_artifact_state(account_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS heroic_artifact_events (
    account_id INT NOT NULL,
    kind VARCHAR(32) NOT NULL,
    event_key VARCHAR(160) NOT NULL,
    recorded_at BIGINT NOT NULL,
    PRIMARY KEY(account_id,kind,event_key),
    FOREIGN KEY(account_id) REFERENCES heroic_artifact_state(account_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS heroic_artifact_receipts (
    account_id INT NOT NULL,
    receipt_key VARCHAR(160) NOT NULL,
    character_id INT NOT NULL,
    earned_exp INT NOT NULL,
    earned_points INT NOT NULL,
    earned_at BIGINT NOT NULL,
    PRIMARY KEY(account_id,receipt_key),
    FOREIGN KEY(account_id) REFERENCES heroic_artifact_state(account_id)
) ENGINE=InnoDB;
