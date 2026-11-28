-- Saved damage skins belong to the character, as on GMS (two characters of one account list different skins and slot
-- counts in SET_FIELD). Every character keeps a copy of what its account had saved, then the account rows go.
ALTER TABLE damageskinsavedatas
    ADD COLUMN charid INT NULL,
    ADD KEY damageskinsavedatas_charid (charid),
    ADD CONSTRAINT damageskinsavedatas_chfk FOREIGN KEY (charid) REFERENCES characters (id) ON DELETE CASCADE;

INSERT INTO damageskinsavedatas (damageskinid, itemid, notsave, description, accid, charid)
    SELECT d.damageskinid, d.itemid, d.notsave, d.description, d.accid, c.id
    FROM damageskinsavedatas d JOIN characters c ON c.accid = d.accid
    WHERE d.charid IS NULL;

DELETE FROM damageskinsavedatas WHERE charid IS NULL;
