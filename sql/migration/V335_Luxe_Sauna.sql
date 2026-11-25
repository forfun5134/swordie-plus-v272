-- Luxe Sauna (GMS v272 event): per account and event season, the total charge time (bonustotal, in 5-second ticks),
-- the total charge time rewards claimed ("30,100," = the 30 and 100 hours rewards) and the time itself (quest-ex
-- 600190's bonusCoupon, bonusUsed, weekCnt and week). GMS shares both with every character of the account; the server
-- copies them into the character's quest-ex 600190 and 600191 at login (LuxeSauna).
CREATE TABLE IF NOT EXISTS luxe_sauna_account (
    accountid INT NOT NULL,
    season INT NOT NULL,
    bonustotal INT NOT NULL DEFAULT 0,
    claimed VARCHAR(32) NOT NULL DEFAULT '',
    bonuscoupon INT NOT NULL DEFAULT 0,
    bonusused INT NOT NULL DEFAULT 0,
    weekcnt INT NOT NULL DEFAULT 0,
    week VARCHAR(8) NOT NULL DEFAULT '',
    PRIMARY KEY (accountid, season)
);
