-- The achievement ranking reads every account's completed achievements (missionid -1, status 2): an index on those
-- two columns serves it without reading the whole table (the primary key starts with the account).
CREATE INDEX achievements_done ON achievements (missionid, status, infoid);
