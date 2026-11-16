package net.swordie.orm.dao;

import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.character.union.UnionStatPreset;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.connection.db.converters.InlinedIntArrayConverter;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** The Legion stat presets of a Legion (union_stat_presets), one row per preset number. */
public class UnionStatPresetDao implements SworDao<UnionStatPreset> {

    private static final Logger log = LogManager.getLogger();

    private static final String SAVE = "INSERT INTO union_stat_presets(unionid, preset, levels, name) VALUES (?, ?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE levels = VALUES(levels), name = VALUES(name)";

    public void saveOrUpdate(Union union, List<UnionStatPreset> presets) {
        if (union == null || union.getId() == 0) {
            return;
        }
        for (int preset = 0; preset < presets.size(); preset++) {
            UnionStatPreset p = presets.get(preset);
            DatabaseManager.executeQuery(SAVE, union.getId(), preset, InlinedIntArrayConverter.toDbColumn(p.levelList()),
                    p.getName());
        }
    }

    public List<UnionStatPreset> byUnion(Union union) {
        List<UnionStatPreset> presets = new ArrayList<>();
        for (var row : DatabaseManager.queryRows("SELECT preset, levels, name FROM union_stat_presets WHERE unionid = ? "
                + "ORDER BY preset", union.getId())) {
            int preset = ((Number) row.get("preset")).intValue();
            if (preset < 0) {
                log.warn("Legion " + union.getId() + " has a stat preset row numbered " + preset);
                continue;
            }
            while (presets.size() <= preset) {
                presets.add(new UnionStatPreset());
            }
            UnionStatPreset p = presets.get(preset);
            p.setLevelList(InlinedIntArrayConverter.fromDbColumn((String) row.get("levels")));
            p.setName((String) row.get("name"));
        }
        return presets;
    }

    @Override
    public UnionStatPreset fromResultSet(ResultSet resultSet, String alias) {
        UnionStatPreset preset = new UnionStatPreset();
        try {
            preset.setLevelList(InlinedIntArrayConverter.fromDbColumn(resultSet.getString(alias + ".levels")));
            preset.setName(resultSet.getString(alias + ".name"));
        } catch (SQLException e) {
            log.error("UnionStatPresetDao.fromResultSet", e);
        }
        return preset;
    }
}
