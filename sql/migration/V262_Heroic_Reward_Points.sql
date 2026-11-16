CREATE TABLE IF NOT EXISTS heroic_rp_wallets (
    user_id INT NOT NULL PRIMARY KEY
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS heroic_rp_evidence (
    character_id INT NOT NULL,
    source_key VARCHAR(40) NOT NULL,
    event_id CHAR(36) NOT NULL,
    observed_at BIGINT NOT NULL,
    consumed BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY(character_id, source_key),
    UNIQUE KEY evidence_event(event_id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS heroic_rp_sources (
    request_id CHAR(36) NOT NULL PRIMARY KEY,
    user_id INT NOT NULL,
    world_id INT NOT NULL,
    character_id INT NOT NULL,
    source_key VARCHAR(40) NOT NULL,
    period_key CHAR(10) NOT NULL,
    event_id CHAR(36) NOT NULL,
    amount INT NOT NULL,
    pending INT NOT NULL,
    earned_at BIGINT NOT NULL,
    expires_at BIGINT NOT NULL,
    UNIQUE KEY source_once(user_id, world_id, source_key, period_key),
    UNIQUE KEY evidence_once(event_id),
    INDEX pending_owner(user_id, expires_at)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS heroic_rp_redemptions (
    request_id CHAR(36) NOT NULL PRIMARY KEY,
    user_id INT NOT NULL,
    day_key CHAR(10) NOT NULL,
    month_key CHAR(7) NOT NULL,
    amount INT NOT NULL,
    credited_at BIGINT NOT NULL,
    INDEX credit_cap(user_id, month_key, day_key)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS heroic_rp_lots (
    request_id CHAR(36) NOT NULL PRIMARY KEY,
    user_id INT NOT NULL,
    remaining INT NOT NULL,
    expires_at BIGINT NOT NULL,
    INDEX spendable_owner(user_id, expires_at)
) ENGINE=InnoDB;
