-- When a saved damage skin from a "(30 Days)" item runs out; NULL for a permanent skin.
ALTER TABLE damageskinsavedatas ADD COLUMN dateExpire DATETIME NULL DEFAULT NULL;
