-- v271 exploration rewards: ten claims per login account per configured reset day.
-- Historical exploration rolls have no claim timestamp, so they cannot be backdated safely.
CREATE TABLE IF NOT EXISTS heroic_collection_daily_rewards (
    user_id INT NOT NULL, game_day CHAR(8) NOT NULL,
    claims INT NOT NULL DEFAULT 0,
    PRIMARY KEY(user_id,game_day),
    CONSTRAINT heroic_collection_daily_range CHECK (claims BETWEEN 0 AND 10)
) ENGINE=InnoDB;
