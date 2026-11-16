CREATE TABLE IF NOT EXISTS heroic_world_map_travel (
    character_id INT NOT NULL PRIMARY KEY,
    rental_until BIGINT NOT NULL DEFAULT 0,
    next_free_at BIGINT NOT NULL DEFAULT 0,
    from_field INT NOT NULL DEFAULT 0,
    to_field INT NOT NULL DEFAULT 0,
    pending_free_at BIGINT NOT NULL DEFAULT 0
) ENGINE=InnoDB;
