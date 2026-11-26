package net.swordie.ms.client.character.quest;

import org.junit.Assert;
import org.junit.Test;

import java.util.Set;

/** Stellar Detectives quests wait, instead of completing empty, until their start script is written. */
public class StellarHoldTest {

    private static final Set<String> WRITTEN = Set.of("q59712s", "q59714e");

    @Test
    public void aStellarQuestWithoutItsStartScriptIsHeld() {
        Assert.assertTrue(StellarHold.isHeld(59713, WRITTEN::contains));
        Assert.assertTrue(StellarHold.isHeld(59741, WRITTEN::contains));
        Assert.assertTrue(StellarHold.isHeld(59757, WRITTEN::contains));
    }

    @Test
    public void aStellarQuestWithItsStartScriptRuns() {
        Assert.assertFalse(StellarHold.isHeld(59712, WRITTEN::contains));
    }

    @Test
    public void fightQuestsAreOnlyCompletedByTheirFight() {
        for (int quest : new int[]{59728, 59729, 59731, 59732, 59734}) {
            Assert.assertTrue(String.valueOf(quest), StellarHold.refusesClientComplete(quest));
        }
    }

    @Test
    public void diaryPagesStillCompleteFromTheClient() {
        Assert.assertFalse(StellarHold.refusesClientComplete(59727)); // Pg. 11, completed by the client
        Assert.assertFalse(StellarHold.refusesClientComplete(59700));
        Assert.assertFalse(StellarHold.refusesClientComplete(2778));
    }

    @Test
    public void otherQuestsAreNeverHeld() {
        Assert.assertFalse(StellarHold.isHeld(59699, s -> false));
        Assert.assertFalse(StellarHold.isHeld(59758, s -> false));
        Assert.assertFalse(StellarHold.isHeld(36010, s -> false));
    }
}
