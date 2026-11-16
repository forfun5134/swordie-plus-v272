-- Heroic NX purchases (with or without a Reward Point share): one row per checkout, written in the same transaction
-- as the NX and Reward Point debits and the locker items.
CREATE TABLE IF NOT EXISTS heroic_cash_purchases (
    request_id CHAR(36) PRIMARY KEY,
    user_id INT NOT NULL,
    world_id INT NOT NULL,
    character_id INT NOT NULL,
    commodity_sn INT NOT NULL,
    paid_nx_prepaid INT NOT NULL,
    paid_nx_credit INT NOT NULL,
    paid_points INT NOT NULL,
    purchased_at BIGINT NOT NULL,
    INDEX cash_purchase_user(user_id,purchased_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS heroic_cash_purchase_items (
    item_id BIGINT PRIMARY KEY,
    request_id CHAR(36) NOT NULL,
    FOREIGN KEY(request_id) REFERENCES heroic_cash_purchases(request_id)
) ENGINE=InnoDB;
