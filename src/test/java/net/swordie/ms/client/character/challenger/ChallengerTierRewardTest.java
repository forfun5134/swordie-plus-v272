package net.swordie.ms.client.character.challenger;

import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;

/**
 * The reward page's claim buttons (UI.wz UIWindowEvent2.img/2606Challengers): a reached tier pays each row once.
 * The window greys a row by reading its own record and key: 600537 {@code r<tier><slot>} for bronze to platinum,
 * 600582 {@code r<tier><slot>} above, holding the row's count so a count row (Sol Erda 3, Spell Trace 100) is done.
 */
public class ChallengerTierRewardTest {

    private MockedStatic<EventGifts> gifts;

    @Before
    public void setUp() {
        gifts = mockStatic(EventGifts.class);
    }

    @After
    public void tearDown() {
        gifts.close();
    }

    private static Char player() {
        Char chr = MockUtil.createPlayer(1, 7, "TierReward", 260);
        chr.setQuestManager(new QuestManager(chr));
        return chr;
    }

    @Test
    public void aReachedTierPaysEachRowOnce() {
        GameDataAssume.wz(); // reads quest or item data from the client files
        Char chr = player();
        chr.getScriptManager().setQRValue(ChallengerMissions.TIER_REWARD_RECORD, "t0", "1");

        assertTrue(ChallengerMissions.claimTierReward(chr, "bronze", 0));
        // bronze is one of the tiers whose rows the window reads from 600537, keyed r<tier><slot>
        assertEquals("1", chr.getScriptManager().getQRValue(ChallengerMissions.TIER_REWARD_RECORD, "r00"));
        gifts.verify(() -> EventGifts.give(org.mockito.ArgumentMatchers.eq(chr), anyInt(), anyInt(), anyString()));

        assertFalse("the same row does not pay twice", ChallengerMissions.claimTierReward(chr, "bronze", 0));
        assertTrue("another row of the same tier still pays", ChallengerMissions.claimTierReward(chr, "bronze", 1));
        // the row's own count, so a count row reaches the window's threshold and greys out
        assertEquals("100", chr.getScriptManager().getQRValue(ChallengerMissions.TIER_REWARD_RECORD, "r01"));
    }

    @Test
    public void anEmeraldRowUsesTheOtherRecord() {
        GameDataAssume.wz(); // reads quest or item data from the client files
        Char chr = player();
        chr.getScriptManager().setQRValue(ChallengerMissions.TIER_REWARD_RECORD, "t4", "1");

        assertTrue(ChallengerMissions.claimTierReward(chr, "emerald", 0));
        assertEquals("1", chr.getScriptManager().getQRValue(ChallengerMissions.TIER_CLAIM_RECORD, "r40"));
        assertNull("the emerald row is not written into the bronze-to-platinum record",
                chr.getScriptManager().getQRValue(ChallengerMissions.TIER_REWARD_RECORD, "r40"));
    }

    @Test
    public void aClaimMadeBeforeTheKeyChangedIsMarkedAndPaysNothing() {
        GameDataAssume.wz(); // reads quest or item data from the client files
        Char chr = player();
        chr.getScriptManager().setQRValue(ChallengerMissions.TIER_REWARD_RECORD, "t0", "1");
        // paid under the old marker before the window's key was matched: bronze slot 0 is 600582 r0
        chr.getScriptManager().setQRValue(ChallengerMissions.TIER_CLAIM_RECORD, "r0", "1");

        assertFalse("the row was already paid, so the click pays nothing",
                ChallengerMissions.claimTierReward(chr, "bronze", 0));
        gifts.verifyNoInteractions();
        assertEquals("the window's key is marked so the button greys out", "1",
                chr.getScriptManager().getQRValue(ChallengerMissions.TIER_REWARD_RECORD, "r00"));
        assertFalse("it stays spent", ChallengerMissions.claimTierReward(chr, "bronze", 0));
        gifts.verifyNoInteractions();
    }

    @Test
    public void anUnreachedTierPaysNothing() {
        Char chr = player();

        assertFalse(ChallengerMissions.claimTierReward(chr, "bronze", 0));
        assertEquals("", chr.getScriptManager().getQRValue(ChallengerMissions.TIER_REWARD_RECORD, "r00"));
    }
}
