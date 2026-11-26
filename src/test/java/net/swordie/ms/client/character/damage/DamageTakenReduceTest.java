package net.swordie.ms.client.character.damage;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * GMS v272 Lethe hits: the client reports the hit before Resilience (Damage Taken -85%) and Guild Expertise I (-10%),
 * and the server sets HP lower by what is left.
 */
public class DamageTakenReduceTest {

    /** Lethe up to: 6396 reported, HP 31768 to 31449 (Resilience + Guild Expertise). */
    @Test
    public void ninetyFivePercentRoundsDown() {
        assertEquals(319, DamageCalc.damageTakenAfterReduce(6396, 95));
        assertEquals(352, DamageCalc.damageTakenAfterReduce(7041, 95));
    }

    /** 1090 reported, HP 4543 to 4380 (Resilience alone, no guild yet). */
    @Test
    public void resilienceAloneLeavesFifteenPercent() {
        assertEquals(163, DamageCalc.damageTakenAfterReduce(1090, 85));
    }

    /** Lethe level: a hit the client reports as lethal (23846 on 16651 HP) leaves 15459. */
    @Test
    public void aHitTheClientCallsLethalCanLeaveHp() {
        assertEquals(16651 - 15459, DamageCalc.damageTakenAfterReduce(23846, 95));
    }

    /** 14 reported, 1 taken. */
    @Test
    public void aSmallHitStillTakesOne() {
        assertEquals(1, DamageCalc.damageTakenAfterReduce(14, 95));
        assertEquals(1, DamageCalc.damageTakenAfterReduce(14, 100));
    }

    @Test
    public void noReductionOrNoDamageKeepsTheHit() {
        assertEquals(3177, DamageCalc.damageTakenAfterReduce(3177, 0));
        assertEquals(0, DamageCalc.damageTakenAfterReduce(0, 95));
    }
}
