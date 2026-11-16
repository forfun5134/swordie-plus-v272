package net.swordie.ms.client.character;

import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Assert;
import org.junit.Test;

import java.util.Map;

import static net.swordie.ms.constants.ServerFeatures.Feature.REBIRTH;

/**
 * What stops a rebirth: Lawry, @rebirth, @menu and sm.rebirth() all ask {@link RebirthModule#getRebirthBlocker}. The
 * cases pass a world's Rebirth switch rather than read this server's saved settings.
 */
public class RebirthBlockerTest {

    /** a new character is far below level 255, so the switch has to be the first thing checked */
    @Test
    public void whileRebirthIsOffNoCharacterCanBeReborn() {
        Assert.assertEquals(RebirthModule.OFF_TEXT, RebirthModule.getRebirthBlockerIgnoringEquips(new Char(),
                FeatureOverrides.worldValues(Map.of(REBIRTH, false))));
    }

    @Test
    public void whileRebirthIsOnTheUsualChecksStillApply() {
        Assert.assertEquals("You must be at least level 255 to be reborn.",
                RebirthModule.getRebirthBlockerIgnoringEquips(MockUtil.createChar(),
                        FeatureOverrides.worldValues(Map.of(REBIRTH, true))));
    }
}
