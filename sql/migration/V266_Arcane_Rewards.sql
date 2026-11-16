-- Arcane rewards: separate character symbols and world-account EXP, durable server clear proofs.
CREATE TABLE IF NOT EXISTS heroic_arcane_daily (
    character_id INT NOT NULL, region INT NOT NULL, period CHAR(10) NOT NULL, quest_id INT NOT NULL,
    PRIMARY KEY(character_id,region,period)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS heroic_arcane_exp (
    account_id INT NOT NULL, region INT NOT NULL, kind CHAR(1) NOT NULL, period CHAR(10) NOT NULL, claims INT NOT NULL,
    PRIMARY KEY(account_id,region,kind,period)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS heroic_arcane_weekly (
    character_id INT NOT NULL, region INT NOT NULL, period CHAR(10) NOT NULL, clears INT NOT NULL, instant INT NOT NULL,
    PRIMARY KEY(character_id,region,period)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS heroic_arcane_completions (
    run_id CHAR(36) NOT NULL, character_id INT NOT NULL, account_id INT NOT NULL, region INT NOT NULL,
    period CHAR(10) NOT NULL, cleared_at BIGINT NOT NULL, claimed BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY(run_id,character_id), KEY pending_arcane(character_id,region,claimed,cleared_at)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS heroic_arcane_unlocks (
    character_id INT NOT NULL, region INT NOT NULL, PRIMARY KEY(character_id,region)
) ENGINE=InnoDB;
