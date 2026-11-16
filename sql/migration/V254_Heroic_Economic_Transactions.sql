CREATE TABLE IF NOT EXISTS heroic_economic_locks (
    scope_key VARCHAR(128) CHARACTER SET ascii COLLATE ascii_bin NOT NULL PRIMARY KEY
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS heroic_economic_receipts (
    scope_key VARCHAR(128) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    operation_key VARCHAR(160) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    attempt_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    committed_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (scope_key, operation_key)
) ENGINE=InnoDB;
