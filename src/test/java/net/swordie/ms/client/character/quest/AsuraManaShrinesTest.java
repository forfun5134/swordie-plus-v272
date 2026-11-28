package net.swordie.ms.client.character.quest;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * House rule: 65514 Hidden Mana Shrines asks for shrine portals that open at random in hunting zones (record 501082
 * CaveToday >= 3), which nothing on the server opened. AsuraManaShrines decides when one opens and keeps the count.
 */
public class AsuraManaShrinesTest {

    private static final long NOW = 1_000_000_000L;

    /** quest on, 0 shrines today, a channel field at the player's level, no portal, no cooldown, the roll won */
    private static boolean mayOpen(boolean questOn, int caveToday, boolean channelField, int mobLevel, int chrLevel,
                                   boolean portalHere, long lastOpened) {
        return AsuraManaShrines.mayOpen(questOn, caveToday, channelField, mobLevel, chrLevel, portalHere,
                lastOpened, NOW);
    }

    @Test
    public void aPortalOpensWhileTheQuestRunsInAHuntingMapAtThePlayersLevel() {
        assertTrue(mayOpen(true, 0, true, 160, 165, false, 0));
    }

    @Test
    public void noPortalWithoutTheQuest() {
        assertFalse(mayOpen(false, 0, true, 160, 165, false, 0));
    }

    @Test
    public void noPortalOnceTodaysShrinesAreDone() {
        assertFalse(mayOpen(true, AsuraManaShrines.DAILY_SHRINES, true, 160, 165, false, 0));
    }

    @Test
    public void noPortalInATownOrFarFromThePlayersLevel() {
        assertFalse(mayOpen(true, 0, false, 160, 165, false, 0));
        assertFalse(mayOpen(true, 0, true, 120, 165, false, 0)); // too weak for a Lv 165
        assertFalse(mayOpen(true, 0, true, 95, 100, false, 0)); // below the quest's own Lv 101
    }

    @Test
    public void onePortalAtATimeAndACooldownBetween() {
        assertFalse(mayOpen(true, 0, true, 160, 165, true, 0));
        assertFalse(mayOpen(true, 0, true, 160, 165, false, NOW - AsuraManaShrines.COOLDOWN_MS + 1));
        assertTrue(mayOpen(true, 0, true, 160, 165, false, NOW - AsuraManaShrines.COOLDOWN_MS));
    }

    @Test
    public void theShrineRemembersTheMapItWasEnteredFrom() {
        assertEquals(240010100, AsuraManaShrines.entryMap("CaveToday=1;date=26/11/28;from=240010100"));
        assertEquals(0, AsuraManaShrines.entryMap("CaveToday=1"));
        assertEquals(0, AsuraManaShrines.entryMap((String) null));
    }

    @Test
    public void theCountStartsAgainOnANewDay() {
        assertEquals(2, AsuraManaShrines.countToday("CaveToday=2;date=26/11/28", "26/11/28"));
        assertEquals(0, AsuraManaShrines.countToday("CaveToday=2;date=26/11/27", "26/11/28"));
        assertEquals(0, AsuraManaShrines.countToday("", "26/11/28"));
        assertEquals(0, AsuraManaShrines.countToday(null, "26/11/28"));
    }
}
