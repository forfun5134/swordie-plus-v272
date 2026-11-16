CREATE TABLE IF NOT EXISTS heroic_beginner_claims (
    character_id INT NOT NULL,
    quest_id INT NOT NULL,
    user_id INT NOT NULL,
    world_id INT NOT NULL,
    scope_key VARCHAR(128) NOT NULL,
    operation_key VARCHAR(160) NOT NULL,
    claimed_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (character_id,quest_id)
) ENGINE=InnoDB;
