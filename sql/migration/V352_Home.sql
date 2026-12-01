-- A character's Home (Querencia): the house's Construction template, the part chosen per part group
-- ("grid key:item;..."), the templates they can build ("1,2,3"), the building customizations (part items) they
-- unlocked, when a rebuild ends (ms, 0 = none),
-- and their furnishings, placed in a house or in the furnishing storage.
CREATE TABLE IF NOT EXISTS homes (
    character_id INT NOT NULL PRIMARY KEY,
    template INT NOT NULL,
    picks VARCHAR(512) NOT NULL DEFAULT '',
    unlocked VARCHAR(512) NOT NULL DEFAULT '',
    parts VARCHAR(4096) NOT NULL DEFAULT '',
    rebuild_until BIGINT NOT NULL DEFAULT 0
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS home_furniture (
    character_id INT NOT NULL,
    sn BIGINT NOT NULL,
    item_id INT NOT NULL,
    placed TINYINT(1) NOT NULL,
    template INT NOT NULL,
    grid_key INT NOT NULL,
    x INT NOT NULL,
    y INT NOT NULL,
    flip TINYINT(1) NOT NULL,
    PRIMARY KEY (character_id, sn)
) ENGINE=InnoDB;
