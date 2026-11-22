package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Test;
import org.mockito.MockedStatic;
import net.swordie.ms.loaders.QuestData;
import org.junit.After;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.ArgumentMatchers.anyInt;

/** The Cash Shop gates of the Challenger passes (commodities 130000122/123). */
public class ChallengerPassCashTest {

    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);

    {
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
    }

    @After
    public void closeQuestData() {
        questData.close();
    }

    private static Char player() {
        Char chr = MockUtil.createPlayer(101, 201, "PassTest", 270);
        chr.setQuestManager(new QuestManager(chr));
        return chr;
    }

    @Test
    public void thePassRecordIsCompletedForTheCashShopCheckQuest() {
        Char chr = player();
        chr.getScriptManager().setQRValue(ChallengerPass.MAIN_RECORD, "start", "1");

        try (MockedStatic<ChallengerWorld> world = mockStatic(ChallengerWorld.class)) {
            world.when(() -> ChallengerWorld.isChallenger(chr)).thenReturn(true);
            ChallengerPass.sync(chr);
        }

        assertEquals(QuestStatus.Started,
                chr.getQuestManager().getQuestById(ChallengerPass.MAIN_RECORD).getStatus());
    }

    @Test
    public void thePremiumPassNeedsTheExpPassAndNeitherIsSoldTwice() {
        Char chr = player();
        assertNull(ChallengerPass.cashShopRefusal(chr, ChallengerPass.EXP_PASS_SN));
        assertNotNull(ChallengerPass.cashShopRefusal(chr, ChallengerPass.PREMIUM_PASS_SN));

        chr.getScriptManager().setQRValue(ChallengerPass.EXP_RECORD, "active", "1");
        assertNotNull("the bought EXP pass is not sold again",
                ChallengerPass.cashShopRefusal(chr, ChallengerPass.EXP_PASS_SN));
        assertNull("the premium pass opens after the EXP pass",
                ChallengerPass.cashShopRefusal(chr, ChallengerPass.PREMIUM_PASS_SN));

        ChallengerPass.markPurchased(chr, ChallengerPass.PREMIUM_PASS_SN);
        assertNotNull("a bought premium pass is not sold again",
                ChallengerPass.cashShopRefusal(chr, ChallengerPass.PREMIUM_PASS_SN));
    }
}
