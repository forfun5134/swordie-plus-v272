-- Characters made before createdtime existed get the earliest date we hold for them: their first completed quest, or
-- their last level up when that is earlier or they have no completed quest.
UPDATE characterstats cs
LEFT JOIN avatardata ad ON ad.characterstat = cs.id
LEFT JOIN characters c ON c.avatardata = ad.id
LEFT JOIN (SELECT questmanager_id, MIN(completedtime) AS first_done
           FROM quests
           WHERE completedtime > '2000-01-01'
           GROUP BY questmanager_id) q ON q.questmanager_id = c.questmanager
SET cs.createdtime = LEAST(cs.lastlevelobtainedtime, COALESCE(q.first_done, cs.lastlevelobtainedtime))
WHERE cs.createdtime IS NULL;
