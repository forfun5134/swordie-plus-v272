-- Before V304 the four Noblesse skills followed the guild level on every server start (91001022 and 91001023 at
-- the level up to 15, 91001024 and 91001025 at the level above 15 up to 15, Skill.wz 9100.img maxLevel 15), so a
-- guild not saved since could hold fewer levels in guildskill than it had in the game, and V304 gave it SP only
-- for the saved ones. Each guild gets those levels back with as much Noblesse SP, so the SP left stays as it was.
-- A guild that already has a level at or above it is left alone; running this again changes nothing.

INSERT INTO guildskill (guildid, skillid, level, expiredate, buycharactername, extendcharactername)
SELECT g.id, s.skillid, 0, NULL, '', ''
FROM guilds g
         JOIN (SELECT 91001022 AS skillid UNION ALL SELECT 91001023 UNION ALL SELECT 91001024 UNION ALL SELECT 91001025) s
WHERE (CASE WHEN s.skillid IN (91001022, 91001023) THEN LEAST(g.`level`, 15)
            ELSE LEAST(GREATEST(g.`level` - 15, 0), 15) END) > 0
  AND NOT EXISTS (SELECT 1 FROM guildskill gs WHERE gs.guildid = g.id AND gs.skillid = s.skillid);

UPDATE guilds g
    JOIN (SELECT gs.guildid,
                 SUM(GREATEST(0, (CASE WHEN gs.skillid IN (91001022, 91001023) THEN LEAST(gg.`level`, 15)
                                       ELSE LEAST(GREATEST(gg.`level` - 15, 0), 15) END) - gs.top)) AS missing
          FROM (SELECT guildid, skillid, MAX(COALESCE(level, 0)) AS top
                FROM guildskill
                WHERE skillid BETWEEN 91001022 AND 91001025
                GROUP BY guildid, skillid) gs
                   JOIN guilds gg ON gg.id = gs.guildid
          GROUP BY gs.guildid) m ON m.guildid = g.id
SET g.noblesseSp = g.noblesseSp + m.missing
WHERE m.missing > 0;

UPDATE guildskill gs
    JOIN guilds g ON g.id = gs.guildid
SET gs.level = CASE WHEN gs.skillid IN (91001022, 91001023) THEN LEAST(g.`level`, 15)
                    ELSE LEAST(GREATEST(g.`level` - 15, 0), 15) END
WHERE gs.skillid BETWEEN 91001022 AND 91001025
  AND COALESCE(gs.level, 0) < (CASE WHEN gs.skillid IN (91001022, 91001023) THEN LEAST(g.`level`, 15)
                                    ELSE LEAST(GREATEST(g.`level` - 15, 0), 15) END);
