package net.swordie.ms.client.character;

import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.DailyEntry;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;

import java.util.Map;

import static net.swordie.ms.constants.ServerFeatures.Feature.HEROIC_CUBE_SHOP;
import static net.swordie.ms.constants.ServerFeatures.Feature.JOB_PATHS;
import static net.swordie.ms.constants.ServerFeatures.Feature.MONSTER_PARK_UNLIMITED;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * An action reads its world's settings once and decides with that one value: the helpers it passes it to decide by
 * the value they're given, even when the world's settings in effect now say otherwise.
 */
public class WorldSettingsReadOnceTest {
    private static final int BERA = WorldId.Bera.getVal();
    private static final int REGULAR_CUBE = 5062028;

    @Rule
    public StandInDatabase db = new StandInDatabase(); // a World reads its auction house as it's made

    @After
    public void restore() {
        FeatureOverrides.clear();
    }

    /** MonsterPark.recordClearLocked reads monster_park_unlimited once and passes it to every limit it checks. */
    @Test
    public void monsterParkLimitsFollowTheValueTheClearRead() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getAccount().getDailyEntries().setRemainingEntries(DailyEntry.MonsterPark, 0); // the world's clears used

        FeatureOverrides.setWorld(BERA, Map.of(MONSTER_PARK_UNLIMITED, false));
        assertNull("unlimited as read: no limit applies", MonsterPark.getClearBlock(chr, true));
        assertEquals(MonsterPark.WORLD_CLEARS, MonsterPark.getWorldClearsLeft(chr, true));
        assertEquals(MonsterPark.WORLD_FREE_CLEARS, MonsterPark.getFreeClearsLeft(chr, true));

        FeatureOverrides.setWorld(BERA, Map.of(MONSTER_PARK_UNLIMITED, true));
        assertNotNull("limited as read: the used world clears block", MonsterPark.getClearBlock(chr, false));
        assertEquals(0, MonsterPark.getWorldClearsLeft(chr, false));
        assertEquals(0, MonsterPark.getFreeClearsLeft(chr, false));
    }

    /** JobPathModule.choosePath reads job_paths once and its blocker uses that value. */
    @Test
    public void choosingAJobPathFollowsTheValueItRead() {
        Char chr = WorldTestUtil.player(WorldType.Normal);

        FeatureOverrides.setWorld(BERA, Map.of(JOB_PATHS, false));
        assertTrue(JobPathModule.canChooseNewPath(chr, FeatureOverrides.worldValues(Map.of(JOB_PATHS, true))));

        FeatureOverrides.setWorld(BERA, Map.of(JOB_PATHS, true));
        assertFalse(JobPathModule.canChooseNewPath(chr, FeatureOverrides.worldValues(Map.of(JOB_PATHS, false))));
    }

    /** HeroicCubeShop.buy reads once: the shop switch, the stock and the price come from that one value. */
    @Test
    public void theCubeShopQuoteFollowsTheValueTheBuyRead() {
        Char chr = WorldTestUtil.player(WorldType.Reboot);

        FeatureOverrides.setWorld(BERA, Map.of(HEROIC_CUBE_SHOP, false));
        assertTrue("open as read", HeroicCubeShop.quote(chr, REGULAR_CUBE, 1,
                FeatureOverrides.worldValues(Map.of(HEROIC_CUBE_SHOP, true))) > 0);
        assertTrue(MenuModule.isHeroicCubeShopOn(chr, FeatureOverrides.worldValues(Map.of(HEROIC_CUBE_SHOP, true))));

        FeatureOverrides.setWorld(BERA, Map.of(HEROIC_CUBE_SHOP, true));
        assertEquals("closed as read", -1, HeroicCubeShop.quote(chr, REGULAR_CUBE, 1,
                FeatureOverrides.worldValues(Map.of(HEROIC_CUBE_SHOP, false))));
    }
}
