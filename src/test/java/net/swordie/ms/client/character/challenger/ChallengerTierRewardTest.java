package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;

public class ChallengerTierRewardTest {

    private static final int BRONZE_0 = 3000, BRONZE_1 = 3001, EMERALD_0 = 3400, MASTER_4_HEROIC = 3706,
            MASTER_4_INTERACTIVE = 3704, CHALLENGER_0 = 9050;
    private static final int SPELL_TRACE = 4009548;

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
        QuestManager qm = new QuestManager(chr);
        chr.setQuestManager(qm);
        for (int record : new int[]{ChallengerMissions.TIER_REWARD_RECORD, ChallengerMissions.TIER_CLAIM_RECORD}) {
            qm.getQuests().put(record, new Quest(record, QuestStatus.NotStarted));
        }
        return chr;
    }

    private static void seed(Char chr, int record, String key, String value) {
        Quest quest = chr.getQuestManager().getQuestById(record);
        quest.replaceProperties(java.util.Map.of(key, value));
    }

    private static String qr(Char chr, int record, String key) {
        return ChallengerMissions.recordValue(chr, record, key);
    }

    @Test
    public void aReachedTierPaysEachRowOnceUpToItsCount() {
        Char chr = player();
        seed(chr, ChallengerMissions.TIER_REWARD_RECORD, "t0", "1");

        assertTrue(ChallengerMissions.claimTierReward(chr, BRONZE_0));
        assertEquals("1", qr(chr, ChallengerMissions.TIER_REWARD_RECORD, "r00"));
        assertFalse(ChallengerMissions.claimTierReward(chr, BRONZE_0));

        assertTrue(ChallengerMissions.claimTierReward(chr, BRONZE_1));
        assertEquals("100", qr(chr, ChallengerMissions.TIER_REWARD_RECORD, "r01"));
        gifts.verify(() -> EventGifts.give(eq(chr), eq(SPELL_TRACE), eq(100), anyString()));
    }

    @Test
    public void emeraldAndUpUseTheirOwnRecord() {
        Char chr = player();
        seed(chr, ChallengerMissions.TIER_REWARD_RECORD, "t4", "1");

        assertTrue(ChallengerMissions.claimTierReward(chr, EMERALD_0));
        assertEquals("1", qr(chr, ChallengerMissions.TIER_CLAIM_RECORD, "r40"));
        String bronzeRecord = qr(chr, ChallengerMissions.TIER_REWARD_RECORD, "r40");
        assertTrue(bronzeRecord == null || bronzeRecord.isEmpty());
    }

    @Test
    public void theWorldsVariantButtonsShareTheKeyWithTheirOwnCount() {
        Char chr = player();
        seed(chr, ChallengerMissions.TIER_REWARD_RECORD, "t7", "1");

        assertTrue(ChallengerMissions.claimTierReward(chr, MASTER_4_HEROIC));
        assertEquals("5", qr(chr, ChallengerMissions.TIER_CLAIM_RECORD, "r74"));
        assertTrue(ChallengerMissions.isTierRewardButton(MASTER_4_INTERACTIVE));
    }

    @Test
    public void anUnreachedTierPaysNothing() {
        Char chr = player();

        assertFalse(ChallengerMissions.claimTierReward(chr, BRONZE_0));
        gifts.verifyNoInteractions();
    }

    @Test
    public void theChallengerTierRowsAreNotClaimableYet() {
        assertFalse(ChallengerMissions.isTierRewardButton(CHALLENGER_0));
    }
}
