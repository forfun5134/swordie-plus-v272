package net.swordie.ms.life.drop;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PersonalBossRewardsTest {
    private static final int EXTREME_KALOS_CHEST = 8881058;
    private static final int KALOS_DETERMINATION = 2634472;
    private static final int HARD_LIMBO = 8881384;
    private static final int DISTORTED_AMBITION = 2638063;
    private static final int ARCANE_WEAPON_BOX = 2633914;

    @Test
    public void heroicOnlyMaterialsStaySharedElsewhere() {
        assertEquals(3, PersonalBossRewards.amountFor(EXTREME_KALOS_CHEST, KALOS_DETERMINATION, true));
        assertEquals(0, PersonalBossRewards.amountFor(EXTREME_KALOS_CHEST, KALOS_DETERMINATION, false));
    }

    @Test
    public void someMaterialsArePersonalOnEveryWorld() {
        assertEquals(2, PersonalBossRewards.amountFor(HARD_LIMBO, DISTORTED_AMBITION, true));
        assertEquals(2, PersonalBossRewards.amountFor(HARD_LIMBO, DISTORTED_AMBITION, false));
    }

    @Test
    public void otherRewardsAreShared() {
        assertEquals(0, PersonalBossRewards.amountFor(EXTREME_KALOS_CHEST, ARCANE_WEAPON_BOX, true));
    }

    @Test
    public void aFighterNeedsTheShareOfTheDamage() {
        assertTrue(PersonalBossRewards.dealtEnough(5, 100, 5));
        assertFalse(PersonalBossRewards.dealtEnough(4, 100, 5));
        assertTrue(PersonalBossRewards.dealtEnough(0, 100, 0));
        assertTrue(PersonalBossRewards.dealtEnough(0, 0, 5));
        assertTrue(PersonalBossRewards.dealtEnough(Long.MAX_VALUE / 20 + 1, Long.MAX_VALUE, 5));
    }

    @Test
    public void grindstonesAreOwnDropsOnHeroicOnly() {
        int[] life = {8880808, 8880845, 8881038, 8881058, 8881745, 8881775, 8881805, 8881904};
        int[] faith = {8880945, 8880975, 8881334, 8881384, 8881624, 8881674, 8881954, 8882013, 8882063};
        for (int mob : life) {
            assertEquals(1, PersonalBossRewards.amountFor(mob, 2539001, true));
            assertEquals(0, PersonalBossRewards.amountFor(mob, 2539001, false));
        }
        for (int mob : faith) {
            assertEquals(1, PersonalBossRewards.amountFor(mob, 2539003, true));
            assertEquals(0, PersonalBossRewards.amountFor(mob, 2539003, false));
        }
    }
}
