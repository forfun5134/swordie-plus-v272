package net.swordie.ms.client.jobs.common;

import org.junit.Assert;
import org.junit.Test;

import java.util.Map;

/** 6th job Origin/Ascent ids, boss-run Ascent uses and cast windows. */
public class SixthJobSkillsTest {

    @Test
    public void originAndAscentIdsAreSixthJobBooksFrom1500() {
        Assert.assertTrue(SixthJobSkills.isOriginOrAscent(1141500)); // a 6th job book (job 114)
        Assert.assertFalse(SixthJobSkills.isOriginOrAscent(1141499));
        Assert.assertFalse(SixthJobSkills.isOriginOrAscent(1121500)); // 4th job book
        Assert.assertFalse(SixthJobSkills.isOriginOrAscent(400041500)); // 5th job range
    }

    @Test
    public void holdingLastsTheActionLengthLikeGms() {
        Assert.assertEquals(7980, SixthJobSkills.holdingMs(181141500)); // Fall of Melin
        Assert.assertEquals(1560, SixthJobSkills.holdingMs(181141502)); // Radiant Spear
        Assert.assertEquals(7200, SixthJobSkills.holdingMs(161141500)); // Rising Azure Dragon: Divided Heavens
        Assert.assertEquals(3090, SixthJobSkills.holdingMs(42141501)); // [Divine Will] Final Rest
        Assert.assertEquals(7080, SixthJobSkills.holdingMs(192141500)); // Dominus: Eye of Eternity
        Assert.assertEquals(0, SixthJobSkills.holdingMs(181001001));
    }

    @Test
    public void everyUseOfTheRunIsFreeOfTheCooldown() {
        var state = new SixthJobSkills.State();
        Object run = new Object();
        Assert.assertTrue(state.startRun(run, Map.of(7, 2)));
        Assert.assertFalse(state.startRun(run, Map.of(7, 2))); // same run: uses kept
        Assert.assertTrue(state.takeUse(run, 7));
        Assert.assertTrue(state.takeUse(run, 7)); // the last use
        Assert.assertFalse(state.takeUse(run, 7)); // spent
        Assert.assertFalse(state.takeUse(run, 8)); // a skill without uses
    }

    @Test
    public void aCastAskedTwiceTakesOneUse() {
        var state = new SixthJobSkills.State();
        Object run = new Object();
        state.startRun(run, Map.of(7, 3));
        for (int cast = 0; cast < 3; cast++) {
            Assert.assertTrue(state.takeUse(run, 7)); // the cooldown check
            Assert.assertTrue(state.tookUse(7)); // the cooldown start of the same cast
            Assert.assertFalse(state.tookUse(7));
        }
        Assert.assertFalse(state.takeUse(run, 7)); // the 4th cast pays the cooldown
        Assert.assertFalse(state.tookUse(7));
    }

    @Test
    public void aFailedTakeLeavesNoUseToCount() {
        var state = new SixthJobSkills.State();
        Object run = new Object();
        state.startRun(run, Map.of(7, 1));
        Assert.assertTrue(state.takeUse(run, 7));
        Assert.assertFalse(state.takeUse(run, 7));
        Assert.assertFalse(state.tookUse(7));
    }

    @Test
    public void leavingTheRunEndsIt() {
        var state = new SixthJobSkills.State();
        Object run = new Object();
        state.startRun(run, Map.of(7, 3));
        Assert.assertFalse(state.takeUse(null, 7));
        Assert.assertFalse(state.takeUse(run, 7)); // gone, even back in the same instance
        Assert.assertTrue(state.startRun(run, Map.of(7, 3)));
    }

    @Test
    public void aWaitingRoomRefillsTheSameRun() {
        var state = new SixthJobSkills.State();
        Object run = new Object();
        state.startRun(run, Map.of(7, 3));
        Assert.assertTrue(state.takeUse(run, 7));
        Assert.assertTrue(state.takeUse(run, 7));
        Assert.assertTrue(state.takeUse(run, 7));
        Assert.assertFalse(state.takeUse(run, 7)); // all three used
        state.refill(run, Map.of(7, 3));
        Assert.assertFalse(state.startRun(run, Map.of(7, 3))); // the boss entry keeps the refilled uses
        Assert.assertTrue(state.takeUse(run, 7));
        Assert.assertTrue(state.takeUse(run, 7));
        Assert.assertTrue(state.takeUse(run, 7));
        Assert.assertFalse(state.takeUse(run, 7));
    }

    @Test
    public void castHitsCountUntilTheWindowEnds() {
        var state = new SixthJobSkills.State();
        Assert.assertFalse(state.inCast(7, 0));
        state.cast(7, 1000);
        Assert.assertTrue(state.inCast(7, 1000));
        Assert.assertFalse(state.inCast(7, 1001));
        Assert.assertFalse(state.inCast(8, 500));
    }
}
