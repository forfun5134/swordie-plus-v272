-- A claimed reward belongs to one collection: the old key let only one account in the database claim each group.
DELETE FROM monster_collection_rewards WHERE collectionid IS NULL;
ALTER TABLE monster_collection_rewards
    MODIFY collectionid INT NOT NULL,
    DROP PRIMARY KEY,
    ADD PRIMARY KEY (collectionid, region, session, groupid);
