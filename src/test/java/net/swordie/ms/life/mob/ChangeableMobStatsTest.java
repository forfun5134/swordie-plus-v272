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

    /** GMS v272 (Hayato ToO Quests Boss Kai.txt 09:17:50.759, 09:20:07.441): the farm's monsters at Lv. 262. */
    @Test
    public void theBlueberryFarmsMonstersAtLevel262() {
        ChangeableMobStats.Stats berry = ChangeableMobStats.statsFor("blueberryFarm", 262);
        Assert.assertEquals(2_712_500_000L, berry.hp());
        Assert.assertEquals(1_775_159L, berry.exp());
        Assert.assertEquals(10_000_000_000L, ChangeableMobStats.statsFor("blueberryFarm_boss", 262).hp());
    }

    /** The farm's only logged level stands in for the others; an exact row still wins, and the boss type stays apart. */
    @Test
    public void theNearestLoggedLevelStandsInForAMissingOne() {
        Assert.assertSame(ChangeableMobStats.statsFor("blueberryFarm", 262), ChangeableMobStats.nearest("blueberryFarm", 290));
        Assert.assertSame(ChangeableMobStats.statsFor("blueberryFarm_boss", 262),
                ChangeableMobStats.nearest("blueberryFarm_boss", 260));
        Assert.assertSame(ChangeableMobStats.statsFor(THEME_DUNGEON, 40), ChangeableMobStats.nearest(THEME_DUNGEON, 40));
        Assert.assertNull(ChangeableMobStats.nearest("noSuchType", 40));
        Assert.assertNull(ChangeableMobStats.nearest(null, 40));
    }
}
