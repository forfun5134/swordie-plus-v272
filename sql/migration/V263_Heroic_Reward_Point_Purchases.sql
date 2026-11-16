CREATE TABLE IF NOT EXISTS heroic_rp_purchases (
    request_id CHAR(36) PRIMARY KEY,
    user_id INT NOT NULL,
    world_id INT NOT NULL,
    character_id INT NOT NULL,
    offer_id INT NOT NULL,
    period_key CHAR(7) NOT NULL,
    packs INT NOT NULL,
    paid_points INT NOT NULL,
    purchased_at BIGINT NOT NULL,
    INDEX rp_purchase_limit(user_id,offer_id,period_key)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS heroic_rp_purchase_items (
    item_id BIGINT PRIMARY KEY,
    request_id CHAR(36) NOT NULL,
    FOREIGN KEY(request_id) REFERENCES heroic_rp_purchases(request_id)
) ENGINE=InnoDB;
