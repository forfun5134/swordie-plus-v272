-- Item Burning Plus missions. A boss proof is one solo clear of one encounter (an instance) by an enrolled character,
-- kept per run so it never counts for another run, practice clears included. A crest week holds the most this week's
-- clears credited (one record per character and week, the week starting Thursday 00:00 UTC); a stage claim holds what
-- the stage spent, so the balance is credited minus spent. A key application is the slot an Ignitia key lit, with the
-- key row it used up. Rows are written with the items they change and outlive the character: no foreign keys.
CREATE TABLE IF NOT EXISTS burning_event_item_boss_proofs (
    run_id BIGINT NOT NULL,
    character_id INT NOT NULL,
    encounter_id VARCHAR(64) CHARACTER SET ascii NOT NULL,
    boss VARCHAR(48) CHARACTER SET ascii NOT NULL,
    difficulty VARCHAR(16) CHARACTER SET ascii NOT NULL,
    practice BOOLEAN NOT NULL,
    world_id INT NOT NULL,
    cleared_at_ms BIGINT NOT NULL,
    recorded_at_ms BIGINT NOT NULL,
    PRIMARY KEY (run_id, character_id, encounter_id, boss, difficulty),
    KEY burning_event_item_boss_proofs_character (character_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS burning_event_item_crest_weeks (
    run_id BIGINT NOT NULL,
    character_id INT NOT NULL,
    week_start_ms BIGINT NOT NULL,
    credited INT NOT NULL,
    boss VARCHAR(48) CHARACTER SET ascii NOT NULL,
    difficulty VARCHAR(16) CHARACTER SET ascii NOT NULL,
    encounter_id VARCHAR(64) CHARACTER SET ascii NOT NULL,
    updated_at_ms BIGINT NOT NULL,
    PRIMARY KEY (run_id, character_id, week_start_ms),
    KEY burning_event_item_crest_weeks_character (character_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS burning_event_item_stage_claims (
    run_id BIGINT NOT NULL,
    character_id INT NOT NULL,
    stage INT NOT NULL,
    crests_spent INT NOT NULL,
    keys_granted INT NOT NULL,
    claimed_at_ms BIGINT NOT NULL,
    PRIMARY KEY (run_id, character_id, stage),
    KEY burning_event_item_stage_claims_character (character_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS burning_event_item_keys (
    run_id BIGINT NOT NULL,
    character_id INT NOT NULL,
    slot INT NOT NULL,
    key_item_sn BIGINT NOT NULL,
    target_item_sn BIGINT NOT NULL,
    applied_at_ms BIGINT NOT NULL,
    PRIMARY KEY (run_id, character_id, slot),
    KEY burning_event_item_keys_character (character_id)
) ENGINE=InnoDB;
