package net.swordie.ms.scripts;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertTrue;

public class RewardRoomCheckTest {

    @Test
    public void theMaplayerOneCouponIsGivenOnlyWithRoomForIt() throws Exception {
        String script = Files.readString(Path.of("scripts/npc/q506720s.py"));
        int check = script.indexOf("sm.canHold(EXP_COUPON)");
        int give = script.indexOf("sm.giveItemWithExpiry(EXP_COUPON");
        int complete = script.indexOf("sm.completeQuestNoRewards(MAPLAYER_ONE_VIDEO)");
        assertTrue(check >= 0 && check < give && give < complete);
    }
}
