-- Winter Countdown progress, one row per account (the account in a world, WinterCountdownStore): the countdown's
-- days, each gift's state (a digit per gift: 0 locked, 1 can claim, 2 claimed), the Special Mission's week and its
-- counts. The character's quest records 102601 and 600180-600183 are written from this row for the client's window.
-- Dates are yyyyMMdd in the server's time zone; times are UTC epoch milliseconds. schedule_stamp is the world's start
-- and D-day the row was made for (start * 100000000 + D-day): a row of another run of the event starts over.
CREATE TABLE IF NOT EXISTS winter_countdown_accounts (
    account_id INT NOT NULL PRIMARY KEY,
    joined_at_ms BIGINT NOT NULL,
    schedule_stamp BIGINT NOT NULL DEFAULT 0,
    countdown_days INT NOT NULL DEFAULT 0,
    last_check_in INT NOT NULL DEFAULT 0,
    countdown_gifts CHAR(15) CHARACTER SET ascii NOT NULL DEFAULT '000000000000000',
    winter_gifts CHAR(15) CHARACTER SET ascii NOT NULL DEFAULT '000000000000000',
    mission_week INT NOT NULL DEFAULT 0,
    week_kills INT NOT NULL DEFAULT 0,
    week_fills INT NOT NULL DEFAULT 0,
    total_fills INT NOT NULL DEFAULT 0,
    coupons_3x INT NOT NULL DEFAULT 0,
    coupons_4x INT NOT NULL DEFAULT 0,
    special_gifts INT NOT NULL DEFAULT 0,
    updated_at_ms BIGINT NOT NULL
) ENGINE=InnoDB;
