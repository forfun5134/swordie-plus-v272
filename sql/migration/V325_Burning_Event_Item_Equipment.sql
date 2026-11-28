-- Item Burning Plus: one progress row per run and enrolled character (its box, then its equipment's stage) and one
-- binding per run, character and body part, naming the item row the event made (ISSUED) or the character's own Zero
-- weapon the event lends its perks to (OVERLAY, with the weapon's own values to give back in snapshot). Rows are
-- written in the same transaction as the items and outlive the character, as the run's other ledgers: no foreign keys.
CREATE TABLE IF NOT EXISTS burning_event_item_progress (
    run_id BIGINT NOT NULL,
    character_id INT NOT NULL,
    user_id INT NOT NULL,
    world_id INT NOT NULL,
    state VARCHAR(16) CHARACTER SET ascii NOT NULL,
    stage INT NOT NULL,
    box_item_sn BIGINT NOT NULL,
    set_id INT NOT NULL,
    expires_at_ms BIGINT NOT NULL,
    granted_at_ms BIGINT NOT NULL,
    updated_at_ms BIGINT NOT NULL,
    PRIMARY KEY (run_id, character_id),
    KEY burning_event_item_progress_character (character_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS burning_event_item_bindings (
    run_id BIGINT NOT NULL,
    character_id INT NOT NULL,
    slot INT NOT NULL,
    kind VARCHAR(16) CHARACTER SET ascii NOT NULL,
    item_sn BIGINT NOT NULL,
    item_template INT NOT NULL,
    stage INT NOT NULL,
    state VARCHAR(16) CHARACTER SET ascii NOT NULL,
    snapshot VARCHAR(1024) CHARACTER SET ascii NULL,
    expires_at_ms BIGINT NOT NULL,
    updated_at_ms BIGINT NOT NULL,
    PRIMARY KEY (run_id, character_id, slot),
    KEY burning_event_item_bindings_character (character_id),
    KEY burning_event_item_bindings_item (item_sn)
) ENGINE=InnoDB;
