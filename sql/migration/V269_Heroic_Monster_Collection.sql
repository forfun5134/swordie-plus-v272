-- Separate monotone Heroic authority: legacy account saves cannot erase progress or replay claims.
CREATE TABLE IF NOT EXISTS heroic_collection_accounts (
    account_id INT NOT NULL PRIMARY KEY, collection_id INT NOT NULL, world_id INT NOT NULL,
    imported BOOLEAN NOT NULL DEFAULT FALSE
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS heroic_collection_rolls (
    account_id INT NOT NULL, source_key VARCHAR(160) NOT NULL,
    box_serial BIGINT NOT NULL DEFAULT 0, payload VARCHAR(255) NOT NULL,
    claimed BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY(account_id,source_key)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS heroic_collection_box_states (
    item_serial BIGINT NOT NULL PRIMARY KEY, account_id INT NOT NULL,
    sequence_number INT NOT NULL DEFAULT 0
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS heroic_collection_mobs (
    account_id INT NOT NULL, mob_id INT NOT NULL, PRIMARY KEY(account_id,mob_id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS heroic_collection_claims (
    account_id INT NOT NULL, region INT NOT NULL, page INT NOT NULL, group_id INT NOT NULL,
    item_id INT NOT NULL, quantity INT NOT NULL, claimed_at BIGINT NOT NULL,
    PRIMARY KEY(account_id,region,page,group_id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS heroic_collection_runs (
    account_id INT NOT NULL, slot INT NOT NULL, run_id CHAR(36) NOT NULL,
    region INT NOT NULL, page INT NOT NULL, group_id INT NOT NULL,
    ends_at BIGINT NOT NULL, minutes INT NOT NULL, tier INT NOT NULL,
    PRIMARY KEY(account_id,slot), UNIQUE KEY collection_run_id(run_id),
    UNIQUE KEY collection_active_row(account_id,region,page,group_id)
) ENGINE=InnoDB;
