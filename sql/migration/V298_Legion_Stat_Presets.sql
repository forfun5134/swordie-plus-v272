-- Legion stats (v272): a level for each of the 16 Legion stats per preset, 1 Legion Point a level.
-- GMS reset every Legion's stats at the v272 patch (all presets 0 on the first login after it), so nothing is
-- carried over from the old boards; unionboards and unionmembers stay as they are (GMS still sends them in
-- UNION_PRESETS at login). Legion Points are not stored: they follow the members' levels and the Legion rank.
CREATE TABLE IF NOT EXISTS union_stat_presets (
    unionid BIGINT NOT NULL,
    preset TINYINT NOT NULL,
    levels VARCHAR(64) NOT NULL DEFAULT '',
    name VARCHAR(16) NOT NULL DEFAULT '',
    PRIMARY KEY (unionid, preset),
    CONSTRAINT union_stat_presets_union FOREIGN KEY (unionid) REFERENCES unions (id) ON DELETE CASCADE
) ENGINE=InnoDB;
