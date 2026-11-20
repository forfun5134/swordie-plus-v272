-- Challenger World: the Cash Shop's CheckQuest for the Challenger EXP Pass (commodity 130000122) is the pass
-- record 506175, and the client reads it as a completed quest. Mark it completed before the character data is sent,
-- so the Cash Shop does not grey the pass on the first login. The record keeps its qrex keys.
UPDATE quests
SET status = 2, completedtime = NOW()
WHERE questmanager_id = 6 AND qrkey = 506175 AND status <> 2;
