CREATE TABLE IF NOT EXISTS heroic_boss_clears (
    character_id INT NOT NULL,
    reset_group VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    period_key VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    reset_at BIGINT NOT NULL,
    PRIMARY KEY (character_id, reset_group, period_key)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS heroic_boss_entries (
    character_id INT NOT NULL,
    reset_group VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    entry_until BIGINT NOT NULL,
    PRIMARY KEY (character_id, reset_group)
) ENGINE=InnoDB;
