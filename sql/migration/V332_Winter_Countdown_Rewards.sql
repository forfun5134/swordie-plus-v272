-- Winter Countdown's rewards per world: a row only where a world's slot differs from the client's (slots 1-30 are the
-- window's item slots, 31-33 its tooltip items); a world with no rows gives the client's. The revision counts a
-- world's saves, so an editor that loaded an older list is refused. No foreign keys: event tables outlive worlds.
CREATE TABLE IF NOT EXISTS winter_countdown_rewards (
    world_id INT NOT NULL,
    slot TINYINT NOT NULL,
    item_id INT NOT NULL,
    count INT NOT NULL,
    symbol_level TINYINT NOT NULL DEFAULT 0,
    updated_by VARCHAR(32) NOT NULL DEFAULT '',
    updated_at_ms BIGINT NOT NULL,
    PRIMARY KEY (world_id, slot)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS winter_countdown_reward_revisions (
    world_id INT NOT NULL PRIMARY KEY,
    revision INT NOT NULL
) ENGINE=InnoDB;
