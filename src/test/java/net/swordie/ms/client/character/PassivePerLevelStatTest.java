package net.swordie.ms.client.character;

import net.swordie.ms.enums.BaseStat;
import org.junit.Assert;
import org.junit.Test;

import java.util.Map;

/** Elemental Harmony (lv2luk 50, "1 for every 2 levels") and Natural Talent (lv2mmp, "MP increases by x per level"). */
public class PassivePerLevelStatTest {

    private static double stat(int level, BaseStat levelVar, long value) {
        return Char.passivePerLevelStat(Map.of(levelVar, value), levelVar, level);
    }

    @Test
    public void elementalHarmonyGivesOneLukPerTwoLevels() {
        Assert.assertEquals(17D, stat(34, BaseStat.lukLv, 50), 0.0001);
        Assert.assertEquals(100D, stat(200, BaseStat.strLv, 50), 0.0001);
    }

    @Test
    public void maxMpPerLevelStaysWholePoints() {
        Assert.assertEquals(80D * 30, stat(30, BaseStat.mmpLv, 80), 0.0001);
    }
}
