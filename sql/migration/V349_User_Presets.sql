-- Game-settings presets a server's admins save from the launcher. The built-in presets stay in the code; an update
-- never changes these rows. values_json is a world's settings as key -> saved text, world_type the type it came from.
CREATE TABLE IF NOT EXISTS user_presets (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(40) NOT NULL,
    world_type VARCHAR(16) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL,
    values_json MEDIUMTEXT NOT NULL,
    created_by INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY user_presets_name (name)
);
