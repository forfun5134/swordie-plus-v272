CREATE TABLE IF NOT EXISTS meso_market_orders (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    char_id INT NOT NULL,
    user_id INT NOT NULL,
    world_id INT NOT NULL,
    buy TINYINT(1) NOT NULL,
    price INT NOT NULL,
    units INT NOT NULL,
    traded INT NOT NULL DEFAULT 0,
    paid BIGINT NOT NULL DEFAULT 0,
    state VARCHAR(3) NOT NULL,
    created BIGINT NOT NULL,
    day INT NOT NULL,
    KEY meso_market_char (char_id, state),
    KEY meso_market_book (world_id, state, buy, price)
);

CREATE TABLE IF NOT EXISTS meso_market_trades (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    world_id INT NOT NULL,
    price INT NOT NULL,
    units INT NOT NULL,
    by_server TINYINT(1) NOT NULL,
    at BIGINT NOT NULL,
    KEY meso_market_trades_world (world_id, at)
);
