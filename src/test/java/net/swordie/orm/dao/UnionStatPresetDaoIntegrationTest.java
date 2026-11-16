package net.swordie.orm.dao;

import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.character.union.UnionStatPreset;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class UnionStatPresetDaoIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    private static final long UNION = 1900301;

    @Before
    public void setup() throws Exception {
        db.migrate("V298_Legion_Stat_Presets.sql");
        db.sql("DELETE FROM union_stat_presets WHERE unionid = " + UNION,
                "REPLACE INTO unions(id, unionCoin, unionRank, presets, activepreset) VALUES(" + UNION + ", 0, 402, 2, 0)");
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
}
