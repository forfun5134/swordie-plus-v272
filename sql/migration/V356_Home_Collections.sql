-- The Home window's Collection tab: the furnishings a Home has registered per collection (GMS 272.3 sends them at the
-- end of SetCollectionInfo, and each new one with controller RPC 63; packet capture SenaMeushi-first-rebuild,
-- 2026-11-23). A furnishing stays registered after it's sold. seq keeps the order they came in.
CREATE TABLE IF NOT EXISTS home_collections (
    character_id INT NOT NULL,
    item_id INT NOT NULL,
    seq INT NOT NULL,
    PRIMARY KEY (character_id, item_id)
) ENGINE=InnoDB;
