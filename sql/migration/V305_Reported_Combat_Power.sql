-- The Combat Power the character's own client last reported (In COMBAT_POWER_REPORT); 0 means none yet
ALTER TABLE characterstats ADD COLUMN reportedCombatPower BIGINT NOT NULL DEFAULT 0;
