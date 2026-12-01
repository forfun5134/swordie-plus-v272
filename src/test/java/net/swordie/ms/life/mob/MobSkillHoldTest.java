package net.swordie.ms.life.mob;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** A skill hold (Mob.extendSkillHold) blocks the mob's next attack and skill for its time, then ends by itself. */
public class MobSkillHoldTest {

    private static final int TEMPLATE = 100100;

    @Test
    public void aNewMobIsNotHeld() {
        Mob mob = new Mob(TEMPLATE);
        assertFalse(mob.isHeldForSkill());
    }

    @Test
    public void holdBlocksAttacksAndSkillsUntilItEnds() throws InterruptedException {
        Mob mob = new Mob(TEMPLATE);
        mob.extendSkillHold(200);
        assertTrue(mob.isHeldForSkill());
        assertFalse(mob.hasSkillDelayExpired());
        assertFalse(mob.tryStartRequestedAttack(System.currentTimeMillis(), 100, 0));
        Thread.sleep(300);
        assertFalse(mob.isHeldForSkill());
        assertTrue(mob.hasSkillDelayExpired());
        assertTrue(mob.tryStartRequestedAttack(System.currentTimeMillis(), 100, 0));
    }

    @Test
    public void aShorterHoldKeepsTheLongerOne() {
        Mob mob = new Mob(TEMPLATE);
        mob.extendSkillHold(60_000);
        mob.extendSkillHold(0);
        assertTrue(mob.isHeldForSkill());
    }
}
