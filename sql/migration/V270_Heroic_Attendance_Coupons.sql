-- Keep the existing custom character calendar. Retain RP coupon source receipts independently of quest saves.
CREATE TABLE IF NOT EXISTS heroic_attendance_coupons (
    character_id INT NOT NULL, month_key CHAR(6) NOT NULL, gift_index INT NOT NULL,
    account_id INT NOT NULL, user_id INT NOT NULL, world_id INT NOT NULL,
    game_day CHAR(8) NOT NULL, item_id INT NOT NULL, quantity INT NOT NULL,
    PRIMARY KEY(character_id,month_key,gift_index)
) ENGINE=InnoDB;
