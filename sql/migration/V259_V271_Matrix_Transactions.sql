CREATE TABLE IF NOT EXISTS heroic_matrix_requests (
    request_id CHAR(36) NOT NULL PRIMARY KEY,
    character_id INT NOT NULL,
    action VARCHAR(24) NOT NULL,
    points_before INT NOT NULL,
    points_after INT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    KEY matrix_character (character_id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS heroic_matrix_special (
    character_id INT NOT NULL PRIMARY KEY,
    core_id INT NOT NULL,
    expires_at BIGINT NOT NULL
) ENGINE=InnoDB;
