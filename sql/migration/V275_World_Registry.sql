-- The server's worlds (WorldRegistryImport, WorldRegistryStore). The next start copies every world file, and every
-- world accounts are in, into world_registry once, and from then on the registry alone defines the worlds. The files
-- stay as they are: world_registry_files keeps each one's SHA-256 so a later start can say which changed.
CREATE TABLE IF NOT EXISTS world_registry (
    world_id INT NOT NULL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    world_type VARCHAR(16) CHARACTER SET ascii NOT NULL,
    channels INT NOT NULL,
    is_open BOOLEAN NOT NULL,
    first_opened_at TIMESTAMP NULL DEFAULT NULL,
    had_character BOOLEAN NOT NULL DEFAULT FALSE,
    pending_type VARCHAR(16) CHARACTER SET ascii NULL,
    type_unverified BOOLEAN NOT NULL DEFAULT FALSE,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    revision BIGINT NOT NULL DEFAULT 0,
    updated_by VARCHAR(64) NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS world_registry_import (
    id TINYINT NOT NULL PRIMARY KEY,
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    completed_at TIMESTAMP NULL DEFAULT NULL,
    CONSTRAINT world_registry_import_one_row CHECK (id = 1)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS world_registry_files (
    file_name VARCHAR(255) NOT NULL PRIMARY KEY,
    sha256 CHAR(64) CHARACTER SET ascii NOT NULL
) ENGINE=InnoDB;

-- A database made by sql/init already has its row, which this leaves alone.
INSERT IGNORE INTO world_registry_import (id) VALUES (1);
