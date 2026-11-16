-- Deliberately no foreign keys to characters: deleting a character must never reset a claim.
CREATE TABLE IF NOT EXISTS heroic_gift_progress (
    user_id INT NOT NULL,
    world_id INT NOT NULL,
    next_action INT NOT NULL DEFAULT 0,
    PRIMARY KEY (user_id, world_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS heroic_gift_claims (
    user_id INT NOT NULL,
    world_id INT NOT NULL,
    stage INT NOT NULL,
    acquisition BOOLEAN NOT NULL,
    recipient_character_id INT NOT NULL,
    box_id INT NOT NULL,
    attempt_id CHAR(36) NOT NULL,
    claimed_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (user_id, world_id, stage, acquisition),
    UNIQUE KEY heroic_gift_attempt (attempt_id)
) ENGINE=InnoDB;
