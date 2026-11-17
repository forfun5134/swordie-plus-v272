package net.swordie.ms.client.jobs.common;

import net.swordie.ms.client.jobs.common.ItemSkillHandler.DawnShield;
import org.junit.Test;

import static net.swordie.ms.client.jobs.common.ItemSkillHandler.DAWN_SHIELD_DRAIN_PERCENT;
import static net.swordie.ms.client.jobs.common.ItemSkillHandler.DAWN_SHIELD_HP_PERCENT;
import static net.swordie.ms.client.jobs.common.ItemSkillHandler.DAWN_SHIELD_REFILL_PERCENT;
import static net.swordie.ms.client.jobs.common.ItemSkillHandler.nextDawnShield;
import static net.swordie.ms.client.jobs.common.ItemSkillHandler.step;
import static org.junit.Assert.assertEquals;

/** Dawn Shield (Breath of Divinity): its size, the drain that never breaks it, and the refill that stops at full. */
public class DawnShieldRulesTest {
    private static final int MAX_HP = 50_000;
    private static final int SIZE = step(MAX_HP, DAWN_SHIELD_HP_PERCENT);

    private static int drain(int current) {
        return nextDawnShield(new DawnShield(current, SIZE), s -> s.current() - step(s.size(), DAWN_SHIELD_DRAIN_PERCENT));
    }

    private static int refill(int current) {
        return nextDawnShield(new DawnShield(current, SIZE), s -> s.current() + step(s.size(), DAWN_SHIELD_REFILL_PERCENT));
    }

    @Test
    public void sizeIsMaxHp() {
        assertEquals(MAX_HP, SIZE);
        assertEquals("never 0, even with no max HP", 1, step(0, DAWN_SHIELD_HP_PERCENT));
    }

    @Test
    public void drainsTwoPercentASecondDownToOne() {
        assertEquals(SIZE - 1_000, drain(SIZE));
        int shield = SIZE;
        for (int second = 0; second < 60; second++) {
            shield = drain(shield);
        }
        assertEquals("a full minute of draining leaves it up", 1, shield);
        assertEquals(1, drain(1));
    }

    @Test
    public void refillsTenPercentAnAttackUpToFull() {
        assertEquals(1 + 5_000, refill(1));
        assertEquals(SIZE, refill(SIZE - 10));
        assertEquals(SIZE, refill(SIZE));
    }

    @Test
    public void smallShieldsStillMove() {
        int tiny = 30; // 2% and 10% of 30 round down to 0: each step is at least 1
        assertEquals(29, nextDawnShield(new DawnShield(30, tiny), s -> s.current() - step(s.size(), DAWN_SHIELD_DRAIN_PERCENT)));
        assertEquals(30, nextDawnShield(new DawnShield(29, tiny), s -> s.current() + step(s.size(), DAWN_SHIELD_REFILL_PERCENT)));
    }
}
