-- HEXA Stat nodes keep their sub slot (the lines a save copied from the main slot) and which slot is in use, or the
-- saved lines and the choice were gone after a relog.
ALTER TABLE hexa_stats
    ADD COLUMN sub_stat0 INT NOT NULL DEFAULT -1,
    ADD COLUMN sub_level0 INT NOT NULL DEFAULT 0,
    ADD COLUMN sub_stat1 INT NOT NULL DEFAULT -1,
    ADD COLUMN sub_level1 INT NOT NULL DEFAULT 0,
    ADD COLUMN sub_stat2 INT NOT NULL DEFAULT -1,
    ADD COLUMN sub_level2 INT NOT NULL DEFAULT 0,
    ADD COLUMN sub_saved TINYINT(1) NOT NULL DEFAULT 0,
    ADD COLUMN using_slot INT NOT NULL DEFAULT 0;
