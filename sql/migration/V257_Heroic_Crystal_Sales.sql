CREATE TABLE IF NOT EXISTS heroic_crystal_world (
    user_id INT NOT NULL, world_id INT NOT NULL, week_key DATE NOT NULL, sold INT NOT NULL DEFAULT 0,
    PRIMARY KEY (user_id,world_id,week_key)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS heroic_crystal_weeklies (
    character_id INT NOT NULL, week_key DATE NOT NULL, slot_no INT NOT NULL,
    full_value BIGINT NOT NULL, item_id BIGINT NOT NULL,
    PRIMARY KEY (character_id,week_key,slot_no)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS heroic_crystal_sales (
    item_id BIGINT NOT NULL PRIMARY KEY, user_id INT NOT NULL, world_id INT NOT NULL,
    character_id INT NOT NULL, week_key DATE NOT NULL,
    kind VARCHAR(8) CHARACTER SET ascii NOT NULL,
    full_value BIGINT NOT NULL, paid BIGINT NOT NULL, replacement BOOLEAN NOT NULL
) ENGINE=InnoDB;
