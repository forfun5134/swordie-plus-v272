CREATE TABLE IF NOT EXISTS service_rewards (
    idempotency_key VARCHAR(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL PRIMARY KEY,
    account_id INT NOT NULL,
    type VARCHAR(16) CHARACTER SET ascii NOT NULL,
    amount INT NOT NULL,
    reason VARCHAR(255) NOT NULL,
    world_id INT NULL,
    created_at BIGINT NOT NULL,
    KEY account_id (account_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
