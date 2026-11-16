CREATE TABLE IF NOT EXISTS heroic_utility_purchases (
    request_id CHAR(36) NOT NULL PRIMARY KEY,
    user_id INT NOT NULL,
    world_id INT NOT NULL,
    character_id INT NOT NULL,
    offer_id INT NOT NULL,
    packs INT NOT NULL,
    paid_mesos BIGINT NOT NULL,
    expires_at BIGINT NOT NULL,
    purchased_at BIGINT NOT NULL,
    INDEX owner_offer (user_id, world_id, offer_id, purchased_at)
) ENGINE=InnoDB;
