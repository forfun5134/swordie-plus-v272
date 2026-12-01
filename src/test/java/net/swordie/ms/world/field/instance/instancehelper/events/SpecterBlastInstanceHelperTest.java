package net.swordie.ms.world.field.instance.instancehelper.events;

import net.swordie.ms.world.field.Field;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SpecterBlastInstanceHelperTest {

    @Test
    public void theRunKeepsTheEntranceAndTheFiveStagesOnly() {
        var helper = new SpecterBlastInstanceHelper();
        for (int map : new int[]{993301100, 993301200, 993301300, 993301400, 993301500, 993301600}) {
            assertTrue(String.valueOf(map), helper.usesField(map));
        }
        for (int map : new int[]{993301000, 993301700, 993301701, 993301702, 993301048, 993301250}) {
            assertFalse(String.valueOf(map), helper.usesField(map));
        }
    }

    @Test
    public void stageMonstersComeOnce() {
        var helper = new SpecterBlastInstanceHelper();
        Field room = new Field(993301200);
        assertTrue(helper.canRespawnMobs(room, 100_000L)); // a wave
        assertTrue(helper.canRespawnMobs(room, 100_010L)); // every spawn point of the same tick joins it
        assertFalse(helper.canRespawnMobs(room, 102_000L)); // no second wave before the next tick
        assertTrue(helper.canRespawnMobs(room, 105_000L)); // the next 5 s tick brings the next wave
    }

    @Test
    public void clearTimeRoundsUpToWholeSeconds() {
        var helper = new SpecterBlastInstanceHelper(10_000L);
        assertEquals(1, helper.clearSeconds(10_000L));
        assertEquals(390, helper.clearSeconds(400_000L));
        assertEquals(391, helper.clearSeconds(400_001L));
    }

    @Test
    public void bestTimeKeepsTheFastestClear() {
        assertEquals(420, SpecterBlastInstanceHelper.bestTime(0, 420));
        assertEquals(380, SpecterBlastInstanceHelper.bestTime(420, 380));
        assertEquals(380, SpecterBlastInstanceHelper.bestTime(380, 500));
    }

    @Test
    public void medalNeedsAClearWithin390Seconds() {
        assertFalse(SpecterBlastInstanceHelper.medalEarned(0));
        assertTrue(SpecterBlastInstanceHelper.medalEarned(1));
        assertTrue(SpecterBlastInstanceHelper.medalEarned(390));
        assertFalse(SpecterBlastInstanceHelper.medalEarned(391));
    }
}
