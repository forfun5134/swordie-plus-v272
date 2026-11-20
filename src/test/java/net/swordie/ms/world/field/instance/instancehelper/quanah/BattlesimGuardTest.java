package net.swordie.ms.world.field.instance.instancehelper.quanah;

import net.swordie.ms.client.character.skills.Option;
import org.junit.Assert;
import org.junit.Test;

/** The Battlesim's invincibility: on every field entered, and (GMS 272.3) for 2 s after a Debuggy revival. */
public class BattlesimGuardTest {

    @Test
    public void aDebuggyRevivalIsTwoSecondsInvincible() {
        Option guard = BattlesimInstanceHelper.guardOption(BattlesimInstanceHelper.DEBUGGY_GUARD_MS);
        Assert.assertEquals(2000, guard.tOption);
        Assert.assertTrue(guard.isInMillis());
        Assert.assertEquals(BattlesimInstanceHelper.ENTRY_GUARD, guard.rOption);
        Assert.assertEquals(1, guard.nOption);
    }

    @Test
    public void theEntryGuardIsUnchanged() {
        Assert.assertEquals(2000, BattlesimInstanceHelper.guardOption(BattlesimInstanceHelper.ENTRY_GUARD_MS).tOption);
    }
}
