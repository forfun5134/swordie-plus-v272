package net.swordie.ms.constants;

import org.junit.Assert;
import org.junit.Test;

import java.util.Map;

public class GmsLikePresetTest {

    @Test
    public void theGmsLikePresetKeepsEveryOfficialValueItHasOneFor() {
        Map<ServerFeatures.Feature, Object> gmsLike = ServerFeatures.Preset.GMS_LIKE.getValues();
        for (ServerFeatures.Feature f : ServerFeatures.Feature.values()) {
            Object official = f.getVanillaValue();
            if (official != null && f.getType() != ServerFeatures.Type.ZONE
                    && f != ServerFeatures.Feature.NEW_PLAYER_MODE) {
                Assert.assertEquals(f.getKey(), official, gmsLike.get(f));
            }
        }
        Assert.assertEquals("classic", gmsLike.get(ServerFeatures.Feature.NEW_PLAYER_MODE));
    }

    @Test
    public void questItemsStopDroppingOnceAQuestHasEnough() {
        Assert.assertEquals(Boolean.TRUE,
                ServerFeatures.Preset.GMS_LIKE.getValues().get(ServerFeatures.Feature.QUEST_DROPS_ONLY_WHILE_NEEDED));
    }

    @Test
    public void plusGiftBoxesAreOffInGmsLikeAndStayOnInHeroic() {
        Assert.assertEquals(Boolean.FALSE,
                ServerFeatures.Preset.GMS_LIKE.getValues().get(ServerFeatures.Feature.PLUS_GIFT_BOXES));
        Assert.assertEquals(Boolean.TRUE,
                ServerFeatures.Preset.HEROIC.getValues().get(ServerFeatures.Feature.PLUS_GIFT_BOXES));
    }

    @Test
    public void theResetTimeZoneDefaultStaysLosAngelesForServersWithNoSavedRow() {
        Assert.assertEquals("America/Los_Angeles", ServerFeatures.Feature.RESET_TIME_ZONE.getDefaultValue());
        Assert.assertEquals("America/Los_Angeles",
                ServerFeatures.Preset.GMS_LIKE.getValues().get(ServerFeatures.Feature.RESET_TIME_ZONE));
    }
}
