-- Noblesse skills are bought with Noblesse SP (GMS v272) instead of following the guild level. Each guild's pool
-- starts at the levels its Noblesse skills already have, so they keep them with nothing left to spend.

ALTER TABLE guilds
    ADD COLUMN noblesseSp int NOT NULL DEFAULT 0;

UPDATE guilds g
SET g.noblesseSp = (SELECT COALESCE(SUM(gs.level), 0)
                    FROM guildskill gs
                    WHERE gs.guildid = g.id
                      AND gs.skillid BETWEEN 91001022 AND 91001025);
