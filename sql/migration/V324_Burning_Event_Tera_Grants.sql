-- Items a Tera Blink mission hands out when it starts (the potion to use, the pet, the necklaces to enhance and
-- transfer), one row per character, run and mission, written in the same transaction as the items. A mission started
-- again (after a lost quest log, another entry or a restart) finds the row and hands out nothing, even when the items
-- have been used up. No foreign key, as burning_event_tera_missions.
CREATE TABLE IF NOT EXISTS burning_event_tera_grants (
    run_id BIGINT NOT NULL,
    character_id INT NOT NULL,
    mission INT NOT NULL,
    user_id INT NOT NULL,
    world_id INT NOT NULL,
    granted_at_ms BIGINT NOT NULL,
    receipt VARCHAR(96) CHARACTER SET ascii NOT NULL,
    PRIMARY KEY (run_id, character_id, mission),
    KEY burning_event_tera_grants_character (character_id)
) ENGINE=InnoDB;
