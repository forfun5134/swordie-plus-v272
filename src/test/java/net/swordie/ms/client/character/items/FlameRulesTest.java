package net.swordie.ms.client.character.items;

import net.swordie.ms.enums.FlameStat;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Which bonus stat lines an equip can roll, and the items flamed despite their type. Levels are the equip's required
 * level; limits are from the MapleStory Wiki's Bonus Stats/Stat Tables.
 */
public class FlameRulesTest {

    private static final boolean WEAPON = true;
    private static final boolean ARMOR = false;

    @Test
    public void speedAndJumpAreForArmorOnly() {
        assertFalse(FlameRules.canRoll(FlameStat.Speed, WEAPON, 200));
        assertFalse(FlameRules.canRoll(FlameStat.Jump, WEAPON, 200));
        assertTrue(FlameRules.canRoll(FlameStat.Speed, ARMOR, 1));
        assertTrue(FlameRules.canRoll(FlameStat.Jump, ARMOR, 1));
    }

    @Test
    public void bossDamageNeedsAWeaponOfLevel90() {
        assertFalse(FlameRules.canRoll(FlameStat.BossDamage, WEAPON, 89));
        assertTrue(FlameRules.canRoll(FlameStat.BossDamage, WEAPON, 90));
        assertFalse(FlameRules.canRoll(FlameStat.BossDamage, ARMOR, 200));
    }

    @Test
    public void allStatsNeedsLevel70OnArmorOnly() {
        assertFalse(FlameRules.canRoll(FlameStat.AllStats, ARMOR, 69));
        assertTrue(FlameRules.canRoll(FlameStat.AllStats, ARMOR, 70));
        assertTrue(FlameRules.canRoll(FlameStat.AllStats, WEAPON, 1));
    }

    @Test
    public void damageIsForWeaponsOnly() {
        assertTrue(FlameRules.canRoll(FlameStat.Damage, WEAPON, 1));
        assertFalse(FlameRules.canRoll(FlameStat.Damage, ARMOR, 200));
    }

    @Test
    public void levelReductionNeedsLevel5() {
        assertFalse(FlameRules.canRoll(FlameStat.LevelReduction, WEAPON, 4));
        assertTrue(FlameRules.canRoll(FlameStat.LevelReduction, WEAPON, 5));
    }

    @Test
    public void otherLinesHaveNoLimits() {
        assertTrue(FlameRules.canRoll(FlameStat.STR, WEAPON, 1));
        assertTrue(FlameRules.canRoll(FlameStat.STRDEX, ARMOR, 1));
        assertTrue(FlameRules.canRoll(FlameStat.Attack, WEAPON, 1));
        assertTrue(FlameRules.canRoll(FlameStat.MaxHP, ARMOR, 1));
    }

    @Test
    public void listedItemsCanBeFlamedDespiteTheirType() {
        assertTrue(FlameRules.isFlameableException(1143471)); // Immortal Legacy, a medal
        assertTrue(FlameRules.isFlameableException(1202287)); // Ancient Slate Replica, a totem
        assertTrue(FlameRules.isFlameableException(1152155)); // Scarlet Shoulder
    }

    @Test
    public void secretRingIsNotAnException() {
        assertFalse(FlameRules.isFlameableException(1113015));
    }

    @Test
    public void otherMedalsAndTotemsAreNotExceptions() {
        assertFalse(FlameRules.isFlameableException(1142000));
        assertFalse(FlameRules.isFlameableException(1202000));
    }
}
