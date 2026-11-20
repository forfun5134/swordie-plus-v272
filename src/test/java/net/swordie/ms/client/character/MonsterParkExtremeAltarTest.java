package net.swordie.ms.client.character;

import org.junit.Assert;
import org.junit.Test;

public class MonsterParkExtremeAltarTest {

    private static MonsterParkExtreme.Run huntedOut() {
        MonsterParkExtreme.Run run = new MonsterParkExtreme.Run();
        for (int mob = 1; mob <= 4; mob++) {
            run.hunt.put(mob, MonsterParkExtreme.KILLS);
        }
        return run;
    }

    @Test
    public void theEnabledAltarsValueSummonsBigfoot() {
        MonsterParkExtreme.Run run = huntedOut();
        int awake = MonsterParkExtreme.setAltar(run, MonsterParkExtreme.ALTAR_ENABLED);

        Assert.assertTrue(MonsterParkExtreme.summons(run, awake));
        Assert.assertFalse(MonsterParkExtreme.summons(run, awake - 1));
    }

    /** Bigfoot got away: the hunt list stays full until the next one comes, but the old altar value is spent. */
    @Test
    public void afterBigfootGetsAwayTheOldAltarValueIsRefusedBeforeTheNextHunt() {
        MonsterParkExtreme.Run run = huntedOut();
        int awake = MonsterParkExtreme.setAltar(run, MonsterParkExtreme.ALTAR_ENABLED);
        MonsterParkExtreme.setAltar(run, MonsterParkExtreme.ALTAR_ACTIVATING);
        int asleep = MonsterParkExtreme.setAltar(run, MonsterParkExtreme.ALTAR_DISABLED);

        Assert.assertTrue(MonsterParkExtreme.huntDone(run));
        Assert.assertFalse(MonsterParkExtreme.summons(run, awake));
        Assert.assertFalse(MonsterParkExtreme.summons(run, asleep));
        Assert.assertFalse(MonsterParkExtreme.summons(run, 0));
    }
}
