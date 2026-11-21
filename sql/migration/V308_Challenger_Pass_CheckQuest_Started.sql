-- Challenger World: the Cash Shop's CheckQuest records are event quests that stay **in progress** while the event
-- runs; completing them made the client mark the EXP/Premium passes "Cannot Be Purchased". Both support records and
-- the pass record stay started, with their qrex keys carrying the progress.
UPDATE quests
SET status = 1, completedtime = NULL
WHERE qrkey IN (506175, 506177, 506178) AND status <> 1;
