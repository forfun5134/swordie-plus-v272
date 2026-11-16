package net.swordie.ms.constants;

import org.junit.Assert;
import org.junit.Test;

/**
 * The Rebirth switch on the launcher's Game page: on by default (how Swordie Plus plays), off in the GMS-like preset,
 * as the official servers have no rebirths.
 */
public class RebirthSwitchTest {

    @Test
    public void theGamePageHasARebirthSwitchThatIsOnByDefault() {
        ServerFeatures.Feature rebirth = ServerFeatures.Feature.getByKey("rebirth");

        Assert.assertNotNull(rebirth);
        Assert.assertEquals(Boolean.TRUE, rebirth.getDefaultValue());
    }

    @Test
    public void theGmsLikePresetTurnsRebirthOff() {
        ServerFeatures.Feature rebirth = ServerFeatures.Feature.getByKey("rebirth");

        Assert.assertNotNull(rebirth);
        Assert.assertEquals(Boolean.FALSE, ServerFeatures.Preset.GMS_LIKE.getValues().get(rebirth));
    }
}
