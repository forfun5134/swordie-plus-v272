package net.swordie.ms.client.character.hexa;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.db.DatabaseException;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.world.WorldType;
import net.swordie.orm.dao.CharDao;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** What a character's HEXA Matrix holds is what it finds after a relog: a save, then a fresh read of the rows. */
public class HexaSaveIntegrationTest {
    @Rule public HeroicTestDatabase db = new HeroicTestDatabase();
    private static final int CHAR_ID = 94721;
    private static final int NODE_I = 50000000;
    private static final int NODE_II = 50000001;
    private static final int ORIGIN_CORE = 10002000;
    private Char chr;

    @Before public void setup() throws Exception {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        if (db.scalar("SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() "
                + "AND table_name='hexa_stats' AND column_name='using_slot'") == 0) {
            db.migrate("V333_Hexa_Stat_Sub_Slot.sql");
        }
        db.sql("DELETE FROM hexa_stats WHERE charid=" + CHAR_ID, "DELETE FROM hexa_skills WHERE charid=" + CHAR_ID);
        chr = db.player(CHAR_ID, CHAR_ID, 94720, WorldType.Reboot);
    }

    @After public void cleanup() throws Exception {
        db.sql("DELETE FROM hexa_stats WHERE charid=" + CHAR_ID, "DELETE FROM hexa_skills WHERE charid=" + CHAR_ID);
        FeatureOverrides.clear();
    }

    /** Saves the character; parts this test doesn't load fail on their own after the HEXA steps ran. */
    private void save() {
        try {
            new CharDao().saveOrUpdate(chr.getAccount(), chr);
        } catch (DatabaseException e) {
            assertTrue(e.getMessage(), e.getMessage().contains("not written"));
            assertTrue(e.getMessage(), !e.getMessage().contains("hexa"));
        }
    }

    private static Char relogged() {
        Char fresh = new Char();
        fresh.setId(CHAR_ID);
        return fresh;
    }

    private static String describe(HexaStat s) {
        StringBuilder b = new StringBuilder().append(s.getCoreId());
        for (int i = 0; i < 3; i++) {
            b.append(' ').append(s.getType(i)).append('/').append(s.getLevel(i));
        }
        b.append(" sub");
        for (int i = 0; i < 3; i++) {
            b.append(' ').append(s.getSubType(i)).append('/').append(s.getSubLevel(i));
        }
        return b.append(" saved ").append(s.isSubSaved()).append(" using ").append(s.getUsingSlot()).toString();
    }

    private static HexaStat stat(int coreId, int... typeLevels) {
        HexaStat stat = new HexaStat(coreId);
        for (int i = 0; i < 3; i++) {
            stat.setType(i, typeLevels[2 * i]);
            stat.setLevel(i, typeLevels[2 * i + 1]);
        }
        return stat;
    }

    @Test public void nodesAndStatSlotsComeBackAfterARelog() {
        HexaSkill origin = new HexaSkill(ORIGIN_CORE, 7);
        chr.getHexaSkills().add(origin);
        HexaStat first = stat(NODE_I, 1, 10, 3, 4, 6, 6);
        first.saveToSubSlot();
        first.setUsingSlot(HexaStat.SUB_SLOT);
        first.setLevel(0, 0);
        first.setLevel(1, 0);
        first.setLevel(2, 0);
        chr.getHexaStats().add(first);
        chr.getHexaStats().add(stat(NODE_II, 2, 3, 5, 1, 0, 0));
        save();

        Char back = relogged();
        assertEquals(List.of(ORIGIN_CORE + " 7"), back.getHexaSkills().stream()
                .map(s -> s.getCoreId() + " " + s.getLevel()).toList());
        assertEquals(chr.getHexaStats().stream().map(HexaSaveIntegrationTest::describe).toList(),
                back.getHexaStats().stream().map(HexaSaveIntegrationTest::describe).toList());
    }

    /** A second save of the same rows goes through the update path: every changed field is written */
    @Test public void changesAfterTheFirstSaveAreKept() {
        HexaSkill origin = new HexaSkill(ORIGIN_CORE, 1);
        chr.getHexaSkills().add(origin);
        HexaStat first = stat(NODE_I, 1, 10, 3, 4, 6, 6);
        chr.getHexaStats().add(first);
        save();

        origin.setLevel(12);
        first.saveToSubSlot();
        first.setUsingSlot(HexaStat.SUB_SLOT);
        first.setType(1, 4);
        first.setLevel(0, 2);
        save();

        Char back = relogged();
        assertEquals(12, back.getHexaSkills().get(0).getLevel());
        assertEquals(describe(first), describe(back.getHexaStats().get(0)));
        assertEquals(1L, (long) back.getHexaStats().size());
    }
}
