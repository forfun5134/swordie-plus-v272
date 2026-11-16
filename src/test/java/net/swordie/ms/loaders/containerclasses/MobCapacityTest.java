package net.swordie.ms.loaders.containerclasses;

import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.WorldId;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.Map;

/**
 * How many monsters a map holds, from its size, its Map.wz mobRate and the monster density settings of its world. The
 * sizes and rates are real maps from the server's data: Arixia's 402000123, 100020000 and the small 104000002.
 */
public class MobCapacityTest {
    private static final int WORLD = WorldId.Bera.getVal();

    @Before
    public void defaults() {
        FeatureOverrides.setWorld(WORLD, Map.of());
    }

    @After
    public void defaultsAgain() {
        FeatureOverrides.clear();
    }

    private static FieldInfo map(int width, int height, double mobRate) {
        FieldInfo info = new FieldInfo(100000000);
        info.setMobRate(mobRate);
        info.setMobCapacity(width, height);
        return info;
    }

    private static FeatureValues settings() {
        return ServerFeatures.forWorld(WORLD);
    }

    private static void useLowSettings() {
        FeatureOverrides.setWorld(WORLD, Map.of(Feature.MOB_SPAWN_RATE, 100, Feature.MOB_CAPACITY_MAX, 40,
                Feature.MOB_CAPACITY_MAX_BUSY, 80));
    }

    @Test
    public void theDefaultsHoldWhatTheServerAlreadyHeld() {
        FieldInfo large = map(2250, 513, 2.4);
        FieldInfo middle = map(1980, 780, 1.5);
        FieldInfo small = map(800, 311, 1.0);

        Assert.assertEquals(60, large.getMobCapacity(1, settings()));
        Assert.assertEquals(90, large.getMobCapacity(5, settings()));
        Assert.assertEquals(49, middle.getMobCapacity(1, settings()));
        Assert.assertEquals(69, middle.getMobCapacity(3, settings()));
        Assert.assertEquals(90, middle.getMobCapacity(5, settings()));
        Assert.assertEquals(8, small.getMobCapacity(1, settings()));
        Assert.assertEquals(16, small.getMobCapacity(5, settings()));
    }

    @Test
    public void lowerSettingsHoldFewerMonsters() {
        useLowSettings();

        Assert.assertEquals(40, map(2250, 513, 2.4).getMobCapacity(1, settings()));
        Assert.assertEquals(80, map(2250, 513, 2.4).getMobCapacity(5, settings()));
        Assert.assertEquals(28, map(1980, 780, 1.5).getMobCapacity(1, settings()));
        Assert.assertEquals(56, map(1980, 780, 1.5).getMobCapacity(5, settings()));
        Assert.assertEquals(4, map(800, 311, 1.0).getMobCapacity(1, settings()));
        Assert.assertEquals(8, map(800, 311, 1.0).getMobCapacity(5, settings()));
    }

    @Test
    public void aSavedChangeReachesAMapAlreadyLoaded() {
        FieldInfo loaded = map(1980, 780, 1.5);
        Assert.assertEquals(49, loaded.getMobCapacity(1, settings()));

        useLowSettings();

        Assert.assertEquals(28, loaded.getMobCapacity(1, settings()));
    }

    @Test
    public void eachSettingOnlyMovesItsOwnPart() {
        FeatureOverrides.setWorld(WORLD, Map.of(Feature.MOB_CAPACITY_MAX, 20));
        Assert.assertEquals(20, map(2250, 513, 2.4).getMobCapacity(1, settings()));
        // at most twice the one-player amount
        Assert.assertEquals(40, map(2250, 513, 2.4).getMobCapacity(5, settings()));

        FeatureOverrides.setWorld(WORLD, Map.of(Feature.MOB_CAPACITY_MAX_BUSY, 70));
        Assert.assertEquals(60, map(2250, 513, 2.4).getMobCapacity(1, settings()));
        Assert.assertEquals(70, map(2250, 513, 2.4).getMobCapacity(5, settings()));

        FeatureOverrides.setWorld(WORLD, Map.of(Feature.MOB_SPAWN_RATE, 350));
        Assert.assertEquals(16, map(800, 311, 1.0).getMobCapacity(1, settings()));
    }

    @Test
    public void aPartyLimitBelowTheOnePlayerAmountNeverRemovesMonsters() {
        FeatureOverrides.setWorld(WORLD, Map.of(Feature.MOB_CAPACITY_MAX_BUSY, 30));

        Assert.assertEquals(60, map(2250, 513, 2.4).getMobCapacity(5, settings()));
    }

    @Test
    public void aMapAlwaysHoldsAtLeastOneMonster() {
        FeatureOverrides.setWorld(WORLD, Map.of(Feature.MOB_SPAWN_RATE, 25));

        Assert.assertEquals(1, map(800, 150, 0.3).getMobCapacity(1, settings()));
    }

    @Test
    public void aFixedCapacityInTheMapDataIgnoresTheSettings() {
        FieldInfo fixed = new FieldInfo(100000000);
        fixed.setMobRate(2.0);
        fixed.setFixedMobCapacity(120);
        fixed.setMobCapacity(2000, 800);
        useLowSettings();

        Assert.assertEquals(120, fixed.getMobCapacity(1, settings()));
        Assert.assertEquals(120, fixed.getMobCapacity(5, settings()));
    }

    @Test
    public void aMapThatWasNeverSizedHoldsTheDefaultAmount() {
        Assert.assertEquals(25, new FieldInfo(100000000).getMobCapacity(1, settings()));
    }
}
