CREATE TABLE IF NOT EXISTS heroic_ursus_rewards (
    instance_id CHAR(36) NOT NULL,
    character_id INT NOT NULL,
    user_id INT NOT NULL,
    account_id INT NOT NULL,
    world_id INT NOT NULL,
    level INT NOT NULL,
    rank_no INT NOT NULL,
    cleared_at BIGINT NOT NULL,
    golden_time BOOLEAN NOT NULL,
    reset_zone VARCHAR(64) NOT NULL,
    meso_rate DECIMAL(16,6) NOT NULL,
    policy_version VARCHAR(64) NOT NULL,
    amount BIGINT NOT NULL,
    paid_at BIGINT NULL,
    PRIMARY KEY(instance_id,character_id),
    KEY pending_ursus(character_id,paid_at,cleared_at)
) ENGINE=InnoDB;
