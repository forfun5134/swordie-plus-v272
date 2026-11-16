-- Each world's own game settings (WorldFeatureBootstrap). On the next start every world gets a full profile copied
-- from what server_features resolved to; server_features, server_feature_log and server_rates stay as they are.
-- A profile has no foreign key, so a world whose file is gone keeps its settings.
CREATE TABLE IF NOT EXISTS world_feature_bootstrap (
    id TINYINT NOT NULL PRIMARY KEY,
    install_origin VARCHAR(16) CHARACTER SET ascii NOT NULL,
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    catalogue_revision INT NOT NULL DEFAULT 0,
    import_digest CHAR(64) CHARACTER SET ascii NULL,
    completed_at TIMESTAMP NULL DEFAULT NULL,
    CONSTRAINT world_feature_bootstrap_one_row CHECK (id = 1)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS world_feature_profiles (
    world_id INT NOT NULL PRIMARY KEY,
    origin VARCHAR(16) CHARACTER SET ascii NOT NULL,
    initial_preset VARCHAR(32) CHARACTER SET ascii NULL,
    catalogue_revision INT NOT NULL,
    revision BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS world_feature_values (
    world_id INT NOT NULL,
    name VARCHAR(64) NOT NULL,
    saved_value VARCHAR(64) NOT NULL,
    default_value VARCHAR(64) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by VARCHAR(64) NULL,
    PRIMARY KEY (world_id, name)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS world_feature_log (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    world_id INT NOT NULL,
    name VARCHAR(64) NOT NULL,
    old_value VARCHAR(64) NULL,
    new_value VARCHAR(64) NULL,
    changed_by VARCHAR(64) NULL,
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_world_feature_log_world (world_id, changed_at)
) ENGINE=InnoDB;

-- An existing database. A brand new one already has its row from sql/init, which this leaves alone.
INSERT IGNORE INTO world_feature_bootstrap (id, install_origin) VALUES (1, 'LEGACY');
