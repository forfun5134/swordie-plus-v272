-- Guild weekly mission at GMS v272's scale: a hunting point is 5,000 kills (was 100) and boss clears give three times
-- the boss points; mission points come from the two, up to 10 a member, and the guild's goal is 200 (was 10,000).
-- Each member's week carries over: its kills become hunting points and kills toward the next one, its boss points
-- are tripled (up to the weekly 800). Each guild's last-week total is scaled to the new goal.

UPDATE guildmembers
SET missionKills = missionHunt * 100 + missionKills,
    missionHunt  = 0;

UPDATE guildmembers
SET missionHunt  = missionKills DIV 5000,
    missionKills = missionKills MOD 5000,
    missionBoss  = LEAST(missionBoss * 3, 800);

-- Last week's total, shown against the new goal: scaled from the old goal to the new one, no higher than it.
UPDATE guilds
SET missionLastPoints = LEAST(ROUND(missionLastPoints * 200 / 10000), 200);
