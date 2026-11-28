package net.swordie.ms.constants;

import net.swordie.ms.enums.CharPotGrade;
import org.junit.Assert;
import org.junit.Test;

/**
 * The Honor EXP an Inner Ability reset costs: Etc.wz InnerAbility.img/OptionRequirePoint (rank, then locked lines).
 * GMS spent 200 per reset at Epic, 1,500 at Unique, 8,000 at Legendary and 11,000 with one line locked.
 */
public class InnerAbilityHonorCostTest {

    private static int cost(CharPotGrade grade, int locked) {
        return GameConstants.getCharPotResetCost(grade) + GameConstants.getCharPotLockCost(locked, grade);
    }

    @Test
    public void resetCostGrowsWithTheRank() {
        Assert.assertEquals(100, cost(CharPotGrade.Rare, 0));
        Assert.assertEquals(200, cost(CharPotGrade.Epic, 0));
        Assert.assertEquals(1500, cost(CharPotGrade.Unique, 0));
        Assert.assertEquals(8000, cost(CharPotGrade.Legendary, 0));
    }

    @Test
    public void lockedLinesCostMoreAtEveryRank() {
        Assert.assertEquals(400, cost(CharPotGrade.Rare, 1));
        Assert.assertEquals(900, cost(CharPotGrade.Rare, 2));
        Assert.assertEquals(1100, cost(CharPotGrade.Epic, 1));
        Assert.assertEquals(2600, cost(CharPotGrade.Epic, 2));
        Assert.assertEquals(3000, cost(CharPotGrade.Unique, 1));
        Assert.assertEquals(5500, cost(CharPotGrade.Unique, 2));
        Assert.assertEquals(11000, cost(CharPotGrade.Legendary, 1));
        Assert.assertEquals(16000, cost(CharPotGrade.Legendary, 2));
    }

    @Test
    public void noLockAddsNothing() {
        for (CharPotGrade grade : CharPotGrade.values()) {
            Assert.assertEquals(0, GameConstants.getCharPotLockCost(0, grade));
        }
    }
}
