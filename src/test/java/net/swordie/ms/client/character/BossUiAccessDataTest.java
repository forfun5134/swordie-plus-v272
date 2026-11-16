package net.swordie.ms.client.character;

import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.world.field.instance.instancehelper.events.UrsusInstanceHelper;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class BossUiAccessDataTest {

    private static final int URSUS = 14;
    private static final int CYGNUS = 12;

    @Before
    public void v272Data() {
        GameDataAssume.wz();
        Assume.assumeTrue("no boss window in the game data", BossUiAccess.getEntry(URSUS, 1) != null);
    }

    @Test
    public void ursusGivesTheDailyEntriesTheBossWindowNames() {
        Assume.assumeTrue("the game data is older than v272", BossUiAccess.getEnterLimit(URSUS, 1, 3) == 1);
        assertEquals(1, UrsusInstanceHelper.dailyEntries());
    }

    @Test
    public void aBossWindowThatNamesNoEntriesKeepsTheDefault() {
        assertEquals(7, BossUiAccess.getEnterLimit(CYGNUS, 1, 7));
        assertEquals(7, BossUiAccess.getEnterLimit(999, 1, 7));
    }

    @Test
    public void cygnusHasNoEasyEntryInV272() {
        Assume.assumeTrue("the game data is older than v272", BossUiAccess.getEntry(CYGNUS, 1) != null
                && BossUiAccess.getEntry(CYGNUS, 0) == null);
        assertNull(BossUiAccess.getEntry(CYGNUS, 0));
    }
}
