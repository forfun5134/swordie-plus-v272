CREATE TABLE IF NOT EXISTS heroic_matrix_special_nodes (
    character_id INT NOT NULL,
    core_id INT NOT NULL,
    expires_at BIGINT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (character_id, core_id)
) ENGINE=InnoDB;
