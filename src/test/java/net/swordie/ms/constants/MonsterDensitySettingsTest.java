package net.swordie.ms.constants;

import org.junit.Assert;
import org.junit.Test;

/**
 * The monster density settings on the launcher's Game page: their defaults are how Swordie Plus plays, and the
 * GMS-like preset only changes the map capacity to the official 100%.
 */
public class MonsterDensitySettingsTest {

    private static ServerFeatures.Feature setting(String key) {
        ServerFeatures.Feature feature = ServerFeatures.Feature.getByKey(key);
        Assert.assertNotNull(key + " should be a setting", feature);
        return feature;
    }

    private static void assertSetting(String key, Object swordiePlus, Object official) {
        ServerFeatures.Feature feature = setting(key);

        Assert.assertEquals(key + " default", swordiePlus, feature.getDefaultValue());
        Assert.assertEquals(key + " in GMS-like", official, ServerFeatures.Preset.GMS_LIKE.getValues().get(feature));
        Assert.assertFalse(key + " needs no restart", feature.isRestartRequired());
    }

    @Test
    public void mapCapacityDefaultsTo175AndIsOfficially100() {
        assertSetting("mob_spawn_rate", 175, 100);
    }

    @Test
    public void onePlayerLimitDefaultsTo60AndStaysInGmsLike() {
        assertSetting("mob_capacity_max", 60, 60);
    }

    @Test
    public void partyLimitDefaultsTo90AndStaysInGmsLike() {
        assertSetting("mob_capacity_max_busy", 90, 90);
    }

    @Test
    public void spawnPointWaitingIsOffInEveryPreset() {
        assertSetting("mob_spawn_spacing", false, false);
    }

    @Test
    public void theOtherPresetsKeepTheDefaults() {
        for (String key : new String[]{"mob_spawn_rate", "mob_capacity_max", "mob_capacity_max_busy",
                "mob_spawn_spacing"}) {
            ServerFeatures.Feature feature = setting(key);
            Assert.assertEquals(feature.getDefaultValue(), ServerFeatures.Preset.SWORDIE_PLUS.getValues().get(feature));
            Assert.assertEquals(feature.getDefaultValue(), ServerFeatures.Preset.CASUAL.getValues().get(feature));
        }
    }

    @Test
    public void valuesOutsideTheRangesAreRefused() {
        Assert.assertNull(setting("mob_spawn_rate").parse("24"));
        Assert.assertNull(setting("mob_spawn_rate").parse("401"));
        Assert.assertNull(setting("mob_capacity_max").parse("9"));
        Assert.assertNull(setting("mob_capacity_max").parse("201"));
        Assert.assertNull(setting("mob_capacity_max_busy").parse("9"));
        Assert.assertNull(setting("mob_capacity_max_busy").parse("301"));
    }
}
