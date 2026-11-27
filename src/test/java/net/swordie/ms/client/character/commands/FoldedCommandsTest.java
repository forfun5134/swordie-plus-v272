package net.swordie.ms.client.character.commands;

import net.swordie.ms.client.character.MenuModule;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import org.junit.Test;

import java.util.EnumMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * @sell, @storage, @enhance, @optimize, @vmatrix, @rebirth and @job follow their service's setting, @burning the Burning
 * settings; @shop and @str/@dex/@int/@luk always work.
 */
public class FoldedCommandsTest {

    private static FeatureValues with(Feature feature, boolean on) {
        return FeatureOverrides.worldValues(Map.of(feature, on));
    }

    @Test
    public void storageWorksWithRemoteStorageOnAndSaysWhyWithItOff() {
        assertNull(PlayerCommands.getOffText("@storage", with(Feature.REMOTE_STORAGE, true)));
        FeatureValues off = with(Feature.REMOTE_STORAGE, false);
        assertEquals(MenuModule.getServiceOffText("storage", off), PlayerCommands.getOffText("@storage", off));
    }

    @Test
    public void eachFoldedCommandFollowsItsService() {
        Map<String, Feature> services = Map.of("sell", Feature.REMOTE_SELL, "storage", Feature.REMOTE_STORAGE,
                "enhance", Feature.REMOTE_ENHANCE, "optimize", Feature.REMOTE_OPTIMIZE,
                "vmatrix", Feature.REMOTE_VMATRIX, "rebirth", Feature.REMOTE_REBIRTH);
        services.forEach((command, feature) -> {
            assertNull(command, PlayerCommands.getOffText(command, with(feature, true)));
            FeatureValues off = with(feature, false);
            assertEquals(command, MenuModule.getServiceOffText(command, off), PlayerCommands.getOffText(command, off));
        });
        FeatureValues noRebirth = with(Feature.REBIRTH, false);
        assertEquals(MenuModule.getServiceOffText("rebirth", noRebirth), PlayerCommands.getOffText("rebirth", noRebirth));
    }

    @Test
    public void shopAlwaysOpens() {
        assertNull(PlayerCommands.getOffText("@shop", with(Feature.REMOTE_SHOPS, false)));
        assertTrue(PlayerCommands.isOn("shop", with(Feature.REMOTE_SHOPS, false)));
    }

    @Test
    public void jobIsListedOnlyWhileJobPathsAreOn() {
        assertTrue(PlayerCommands.isOn("job", with(Feature.JOB_PATHS, true)));
        assertFalse(PlayerCommands.isOn("job", with(Feature.JOB_PATHS, false)));
    }

    @Test
    public void theCubeShopCommandFollowsTheCubeShop() {
        assertNull(PlayerCommands.getOffText("cubeshop", with(Feature.HEROIC_CUBE_SHOP, true)));
        assertEquals(PlayerCommands.CUBE_SHOP_OFF_TEXT,
                PlayerCommands.getOffText("cubeshop", with(Feature.HEROIC_CUBE_SHOP, false)));
    }

    private static FeatureValues everyCommandSwitchOff(Map<Feature, Object> more) {
        Map<Feature, Object> m = new EnumMap<>(Feature.class);
        for (Feature f : Feature.values()) {
            if (f.getCategory() == ServerFeatures.Category.COMMANDS && f.getType() == ServerFeatures.Type.BOOL) {
                m.put(f, false);
            }
        }
        m.putAll(more);
        return FeatureOverrides.worldValues(m);
    }

    @Test
    public void statCommandsAlwaysWork() {
        FeatureValues off = everyCommandSwitchOff(Map.of());
        for (String command : new String[]{"str", "dex", "int", "luk"}) {
            assertNull(command, PlayerCommands.getOffText(command, off));
            assertTrue(command, PlayerCommands.isOn(command, off));
        }
    }

    @Test
    public void burningFollowsTheBurningSettings() {
        FeatureValues burning = everyCommandSwitchOff(Map.of(Feature.BURNING, true));
        assertNull(PlayerCommands.getOffText("@burning", burning));
        assertTrue(PlayerCommands.isOn("@burning", burning));
        FeatureValues none = everyCommandSwitchOff(Map.of(Feature.BURNING, false, Feature.TERA_BURNING, false));
        assertNull("@burning end still runs", PlayerCommands.getOffText("@burning", none));
        assertFalse(PlayerCommands.isOn("@burning", none));
        FeatureValues tera = everyCommandSwitchOff(Map.of(Feature.BURNING, false, Feature.TERA_BURNING, true,
                Feature.CHALLENGER_WORLD, true));
        assertTrue(PlayerCommands.isOn("@burning", tera));
    }

    @Test
    public void commandsWithTheirOwnSwitchKeepIt() {
        assertEquals(PlayerCommands.OFF_TEXT, PlayerCommands.getOffText("@go", with(Feature.CMD_GO, false)));
        assertNull(PlayerCommands.getOffText("@go", with(Feature.CMD_GO, true)));
    }
}
