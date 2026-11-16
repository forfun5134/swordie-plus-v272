package net.swordie.ms.constants;

import org.junit.Assert;
import org.junit.Test;

/** The level-banded extra potions on every monster are not in GMS; they stay on by default, the official value is off. */
public class GenericLevelDropsSwitchTest {

    @Test
    public void extraLevelDropsAreOnByDefault() {
        ServerFeatures.Feature extra = ServerFeatures.Feature.getByKey("generic_level_drops");

        Assert.assertNotNull(extra);
        Assert.assertEquals(Boolean.TRUE, extra.getDefaultValue());
    }
}
