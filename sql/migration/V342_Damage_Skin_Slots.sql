-- Damage Skin Storage slots of the account: 35 to start, one more per Damage Skin Slot Expansion Coupon, up to 96.
ALTER TABLE accounts ADD COLUMN damageSkinSlots INT NOT NULL DEFAULT 35;
