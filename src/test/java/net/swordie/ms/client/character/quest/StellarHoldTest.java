package net.swordie.ms.client.character.quest;

import org.junit.Assert;
import org.junit.Test;

/** Stellar Detectives chapters that their map script completes ignore the client's own complete request. */
public class StellarHoldTest {

    @Test
    public void fightQuestsAreOnlyCompletedByTheirFight() {
        for (int quest : new int[]{59728, 59729, 59731, 59732, 59734}) {
            Assert.assertTrue(String.valueOf(quest), StellarHold.refusesClientComplete(quest));
        }
    }

    @Test
    public void theEndingIsCompletedByItsScene() {
        Assert.assertTrue(StellarHold.refusesClientComplete(59741));
    }

    @Test
    public void otherChaptersStillCompleteFromTheClient() {
        Assert.assertFalse(StellarHold.refusesClientComplete(59727)); // Pg. 11, completed by the client
        Assert.assertFalse(StellarHold.refusesClientComplete(59737)); // no start script, nothing to do
        Assert.assertFalse(StellarHold.refusesClientComplete(59700));
        Assert.assertFalse(StellarHold.refusesClientComplete(2778));
    }

    @Test
    public void theEndingPlaysAgainOnLoginIfItNeverOpened() {
        Assert.assertTrue(StellarHold.replaysEndingOnLogin(true, 240010000)); // left before the accept hook ran
        Assert.assertFalse(StellarHold.replaysEndingOnLogin(true, 867111039)); // in the ending: its map replays it
        Assert.assertFalse(StellarHold.replaysEndingOnLogin(false, 240010000)); // done, or not accepted
    }
}
