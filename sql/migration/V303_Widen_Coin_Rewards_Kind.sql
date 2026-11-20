-- coin_rewards.kind holds what an account was paid or has bought. The Challenger World's Item Burning Plus and
-- Arcane Seal ledgers write item_burning_plus (18 characters), longer than the old VARCHAR(16): the write of the
-- once-per-account start failed on the truncation, so Item Burning Plus could not be started.
ALTER TABLE coin_rewards MODIFY COLUMN kind VARCHAR(32) NOT NULL;
