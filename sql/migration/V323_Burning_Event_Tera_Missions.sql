-- Tera Blink missions a character completed in a run, one row each, written in the same transaction as the mission's
-- items and the character's stats after its EXP. The row is the proof that the mission's EXP and items were given: a
-- repeated or replayed completion finds it and gives nothing. The next mission is the first one without a row. The
-- instance itself (timer, map copy) is never stored. No foreign key to characters or runs, so a deleted character or a
-- removed run keeps this history.
-- The *_from columns are the character's stats before the EXP, *_to the stored stats after it. state is what became of
-- the live gain (each level up's class hooks: job advancements, skills, level milestones): PUBLISHED once a save of the
-- character has stored it. An UNPUBLISHED row is replayed at the next login, but only while the character is still at
-- exactly the *_to (or the *_from) stats; a character at neither has its rows set ABANDONED, never replayed, and kept
-- with both snapshots for a look.
CREATE TABLE IF NOT EXISTS burning_event_tera_missions (
    run_id BIGINT NOT NULL,
    character_id INT NOT NULL,
    mission INT NOT NULL,
    user_id INT NOT NULL,
    world_id INT NOT NULL,
    quest_id INT NOT NULL,
    exp BIGINT NOT NULL,
    automatic BOOLEAN NOT NULL,
    completed_at_ms BIGINT NOT NULL,
    receipt VARCHAR(96) CHARACTER SET ascii NOT NULL,
    level_from INT NOT NULL,
    exp_from BIGINT NOT NULL,
    ap_from INT NOT NULL,
    sp_from INT NOT NULL,
    str_from INT NOT NULL,
    dex_from INT NOT NULL,
    int_from INT NOT NULL,
    luk_from INT NOT NULL,
    max_hp_from INT NOT NULL,
    max_mp_from INT NOT NULL,
    sp_pools_from VARCHAR(128) CHARACTER SET ascii NOT NULL,
    level_to INT NOT NULL,
    exp_to BIGINT NOT NULL,
    ap_to INT NOT NULL,
    sp_to INT NOT NULL,
    str_to INT NOT NULL,
    dex_to INT NOT NULL,
    int_to INT NOT NULL,
    luk_to INT NOT NULL,
    max_hp_to INT NOT NULL,
    max_mp_to INT NOT NULL,
    sp_pools_to VARCHAR(128) CHARACTER SET ascii NOT NULL,
    state VARCHAR(16) CHARACTER SET ascii NOT NULL,
    PRIMARY KEY (run_id, character_id, mission),
    KEY burning_event_tera_missions_character (character_id),
    KEY burning_event_tera_missions_state (character_id, state)
) ENGINE=InnoDB;
