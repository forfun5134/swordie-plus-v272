package net.swordie.ms.client.character.potential;

import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.CharPotGrade;
import org.junit.Assert;
import org.junit.Test;

/**
 * Which ranks an ability comes in and the levels it rolls there, from its Skill.wz 7000.img maxLevel. The ranges are
 * the ones seen in 198 GMS Honor EXP resets (Evan Inner Ability Reset 20:33:42-20:37): maxLevel 40 lines roll 5-10,
 * 15-20, 25-30, 35-40 from Rare up; Attack Increase (maxLevel 30) 5-10 at Epic, 15-20 at Unique; Boss Damage
 * (maxLevel 20) 9 at Unique, 18 at Legendary; Attack Speed (maxLevel 10) only Legendary, level 7.
 */
public class InnerAbilityRankRangeTest {

    private static final int STAT_MAX_LEVEL = 40; // STR, Buff Duration (bufftimeR x+u(x/4))
    private static final int ATTACK_MAX_LEVEL = 30;
    private static final int BOSS_DAMAGE_MAX_LEVEL = 20; // bdR x
    private static final int ATTACK_SPEED_MAX_LEVEL = 10;
    private static final int ROLLS = 500;

    private static final int RARE = CharPotGrade.Rare.ordinal();
    private static final int EPIC = CharPotGrade.Epic.ordinal();
    private static final int UNIQUE = CharPotGrade.Unique.ordinal();
    private static final int LEGENDARY = CharPotGrade.Legendary.ordinal();

    private static void assertRolls(int maxLevel, int grade, int min, int max) {
        boolean sawMin = false;
        boolean sawMax = false;
        for (int i = 0; i < ROLLS; i++) {
            int slv = CharacterPotentialMan.rollLevel(maxLevel, grade);
            Assert.assertTrue("maxLevel " + maxLevel + " grade " + grade + " rolled " + slv, slv >= min && slv <= max);
            sawMin |= slv == min;
            sawMax |= slv == max;
        }
        Assert.assertTrue(sawMin && sawMax);
    }

    @Test
    public void statLinesComeInEveryRank() {
        for (int grade = RARE; grade <= LEGENDARY; grade++) {
            Assert.assertTrue(CharacterPotentialMan.comesInRank(STAT_MAX_LEVEL, grade));
        }
        assertRolls(STAT_MAX_LEVEL, RARE, 5, 10);
        assertRolls(STAT_MAX_LEVEL, EPIC, 15, 20);
        assertRolls(STAT_MAX_LEVEL, UNIQUE, 25, 30);
        assertRolls(STAT_MAX_LEVEL, LEGENDARY, 35, 40);
    }

    @Test
    public void legendaryBuffDurationStartsAt44Percent() {
        int lowest = STAT_MAX_LEVEL;
        for (int i = 0; i < ROLLS; i++) {
            lowest = Math.min(lowest, CharacterPotentialMan.rollLevel(STAT_MAX_LEVEL, LEGENDARY));
        }
        int buffDuration = lowest + (int) Math.ceil(lowest / 4.0); // bufftimeR x+u(x/4)
        Assert.assertEquals(44, buffDuration);
    }

    @Test
    public void attackStartsAtEpic() {
        Assert.assertFalse(CharacterPotentialMan.comesInRank(ATTACK_MAX_LEVEL, RARE));
        assertRolls(ATTACK_MAX_LEVEL, EPIC, 5, 10);
        assertRolls(ATTACK_MAX_LEVEL, UNIQUE, 15, 20);
        assertRolls(ATTACK_MAX_LEVEL, LEGENDARY, 25, 30);
    }

    @Test
    public void bossDamageIsUniqueOrLegendary() {
        Assert.assertFalse(CharacterPotentialMan.comesInRank(BOSS_DAMAGE_MAX_LEVEL, RARE));
        Assert.assertFalse(CharacterPotentialMan.comesInRank(BOSS_DAMAGE_MAX_LEVEL, EPIC));
        assertRolls(BOSS_DAMAGE_MAX_LEVEL, UNIQUE, 5, 10);
        assertRolls(BOSS_DAMAGE_MAX_LEVEL, LEGENDARY, 15, 20);
    }

    @Test
    public void attackSpeedIsLegendaryOnly() {
        for (int grade = RARE; grade < LEGENDARY; grade++) {
            Assert.assertFalse(CharacterPotentialMan.comesInRank(ATTACK_SPEED_MAX_LEVEL, grade));
        }
        assertRolls(ATTACK_SPEED_MAX_LEVEL, LEGENDARY, 5, 10);
    }

    @Test
    public void aLineSavedBelowItsFirstRankRerollsInItsFirstRank() {
        assertRolls(BOSS_DAMAGE_MAX_LEVEL, RARE, 5, 10);
    }

    /**
     * Miracle Circulator: every line of 10 GMS 272 results (gms-1112-v272-friend1112/6.txt 18:33:16-18:33:40) had the
     * top level of its rank: LUK Epic 20, STR/DEX Rare 10, Attack Epic 10, STR/LUK Unique 30, Drop Rate Legendary 40.
     */
    @Test
    public void miracleCirculatorGivesTheTopOfEachRank() {
        Assert.assertTrue(ItemConstants.isTopValueCirculator(5062800));
        Assert.assertFalse(ItemConstants.isTopValueCirculator(2702000));
        Assert.assertEquals(10, CharacterPotentialMan.topLevel(STAT_MAX_LEVEL, RARE));
        Assert.assertEquals(20, CharacterPotentialMan.topLevel(STAT_MAX_LEVEL, EPIC));
        Assert.assertEquals(30, CharacterPotentialMan.topLevel(STAT_MAX_LEVEL, UNIQUE));
        Assert.assertEquals(40, CharacterPotentialMan.topLevel(STAT_MAX_LEVEL, LEGENDARY));
        Assert.assertEquals(10, CharacterPotentialMan.topLevel(ATTACK_MAX_LEVEL, EPIC));
    }
}
