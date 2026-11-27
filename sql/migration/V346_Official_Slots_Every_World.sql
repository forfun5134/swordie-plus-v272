-- Every world has the official slots. Every slot open gives way to three numbers a server owner can raise per world:
-- character slots per world, extra inventory slots and extra storage slots, 0 (official) until set. Nothing here
-- lowers a login's character slots, an inventory tab, a storage, a Beauty Album or familiar storage.
DELETE FROM world_feature_values WHERE name = 'max_slots';
DELETE FROM server_features WHERE name = 'max_slots';
