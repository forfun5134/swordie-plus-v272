package net.swordie.ms.life.mob;

import org.junit.Assert;
import org.junit.Test;

/** Theme dungeon monsters at the character's level, against GMS (Ren 2nd Job and Gold Beach, Night Walker 1). */
public class ChangeableMobStatsTest {

    private static final String THEME_DUNGEON = "TDungeon30to60";

    @Test
    public void aLevel40CharactersMonstersHaveTheLevel40Stats() {
        ChangeableMobStats.Stats s = ChangeableMobStats.statsFor(THEME_DUNGEON, 40);
        Assert.assertNotNull(s);
        Assert.assertEquals(1900, s.hp());
        Assert.assertEquals(72, s.exp());
        Assert.assertEquals(200, s.pad());
        Assert.assertEquals(250, s.pushed());
    }

    @Test
    public void everyLevelOfTheDungeonIsThere() {
        for (int level = 30; level <= 59; level++) {
            Assert.assertNotNull("level " + level, ChangeableMobStats.statsFor(THEME_DUNGEON, level));
        }
    }

    @Test
    public void aLevelGmsWasNeverSeenAtKeepsTheMonstersOwnStats() {
        Assert.assertNull(ChangeableMobStats.statsFor(THEME_DUNGEON, 60));
        Assert.assertNull(ChangeableMobStats.statsFor("TDungeon30to60Boss", 40));
        Assert.assertNull(ChangeableMobStats.statsFor(null, 40));
    }
}
