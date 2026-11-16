package net.swordie.orm.dao;

import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.character.union.UnionStatPreset;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

public class UnionStatPresetDaoIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    private static final long UNION = 1900301;
    private static final int LEGENDARY_II = 402;
    /** lethe-friend 1619 16:20:11.927: the levels of the preset GMS saved (STR 15, ATT 15, Crit Dmg 40, ...). */
    private static final byte[] GMS_SAVE = {15, 0, 0, 0, 15, 0, 0, 0, 40, 0, 0, 8, 0, 40, 0, 40};

    private long reloadedUnion;

    @Before
    public void setup() throws Exception {
        db.migrate("V298_Legion_Stat_Presets.sql");
        db.sql("DELETE FROM union_stat_presets WHERE unionid = " + UNION,
                "REPLACE INTO unions(id, unionCoin, unionRank, presets, activepreset) VALUES(" + UNION + ", 0, 402, 2, 0)");
        EtcData.setUnionStatTable(EtcData.readUnionStatTable(
                new WzFile("src/test/resources/legion-v272/Etc.wz").getChild("mapleUnion.img")));
    }

    @After
    public void cleanup() throws Exception {
        EtcData.setUnionStatTable(null);
        if (reloadedUnion != 0) {
            db.sql("DELETE FROM unions WHERE id = " + reloadedUnion);
        }
    }

    @Test
    public void presetsComeBackInTheirSlotsWithLevelsAndNames() throws Exception {
        Union union = new Union();
        union.setId(UNION);
        List<UnionStatPreset> presets = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            presets.add(new UnionStatPreset());
        }
        byte[] levels = new byte[UnionStatPreset.STAT_COUNT];
        levels[0] = 15;
        levels[15] = 40;
        presets.get(2).setLevels(levels);
        presets.get(2).setName("Bossing");
        var dao = (UnionStatPresetDao) SworDaoFactory.getByClass(UnionStatPreset.class);
        dao.saveOrUpdate(union, presets);
        levels[0] = 10;
        presets.get(2).setLevels(levels);
        dao.saveOrUpdate(union, presets);

        List<UnionStatPreset> loaded = dao.byUnion(union);
        assertEquals(3, loaded.size());
        assertEquals(10, loaded.get(2).getLevel(0));
        assertEquals(40, loaded.get(2).getLevel(15));
        assertEquals(50, loaded.get(2).getPointsUsed());
        assertEquals("Bossing", loaded.get(2).getName());
        assertEquals(0, loaded.get(0).getPointsUsed());
        assertEquals(3, db.scalar("SELECT COUNT(*) FROM union_stat_presets WHERE unionid = " + UNION));
    }

    /** A Legion that was never saved gets its row with the account save, and its presets come back on the next load. */
    @Test
    public void aSavedPresetIsStillThereAfterTheLegionIsLoadedAgain() {
        Union union = new Union();
        union.setUnionRank(LEGENDARY_II);
        union.setUnionBoards(new ArrayList<>());
        union.getStatPresets().get(0).setLevels(GMS_SAVE);
        var unionDao = (UnionDao) SworDaoFactory.getByClass(Union.class);
        unionDao.saveOrUpdate(union);
        reloadedUnion = union.getId();
        assertNotEquals(0, reloadedUnion);

        var rows = DatabaseManager.executeSelect(unionDao, "SELECT * FROM unions u WHERE u.id = ?", "u", reloadedUnion);
        assertEquals(1, rows.size());
        Union loaded = (Union) rows.get(0);
        assertEquals(EtcData.getUnionStatTable().presetCount(), loaded.getStatPresets().size());
        assertEquals(union.getStatPreset(0).levelList(), loaded.getStatPreset(0).levelList());
        assertEquals(158, loaded.getStatPreset(0).getPointsUsed());
        assertEquals(0, loaded.getStatPreset(1).getPointsUsed());
    }
}
