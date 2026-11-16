package net.swordie.ms.world.settings;

import net.swordie.ms.client.character.challenger.ChallengerWorld;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Preset;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.world.WorldConfig;
import org.junit.Test;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** A new Challenger World (GMS world 52, Challenger-Heroic) and the shipped world files. */
public class ChallengerWorldDefaultsTest {

    private static final List<Feature> V272_EVENTS = List.of(Feature.BURNING, Feature.TERA_BURNING,
            Feature.BURNING_SKILLS, Feature.HYPER_BLINK, Feature.BURNING_LEVEL_REWARDS);

    @Test
    public void theClientsChallengerWorldsStartAsChallengerWorlds() {
        for (WorldId world : List.of(WorldId.Burning, WorldId.BurningEU, WorldId.Challenger)) {
            assertTrue(world.name(), ChallengerWorld.isClientChallengerWorld(world.getVal()));
        }
        for (WorldId world : List.of(WorldId.Bera, WorldId.Kronos, WorldId.Scania)) {
            assertFalse(world.name(), ChallengerWorld.isClientChallengerWorld(world.getVal()));
        }
        assertEquals(true, WorldFeatureBootstrap.presetValues(WorldId.Challenger.getVal(), Preset.HEROIC)
                .get(Feature.CHALLENGER_WORLD));
        assertEquals(false, WorldFeatureBootstrap.presetValues(WorldId.Kronos.getVal(), Preset.HEROIC)
                .get(Feature.CHALLENGER_WORLD));
    }

    @Test
    public void theHeroicChallengerWorldHasGmsV272Events() {
        Map<Feature, Object> values = WorldFeatureBootstrap.presetValues(WorldId.Challenger.getVal(), Preset.HEROIC);
        for (Feature f : V272_EVENTS) {
            assertEquals(f.getKey(), true, values.get(f));
        }
        assertEquals(-1, values.get(Feature.CHALLENGER_LEAP_WORLD));
        assertEquals(-1, WorldFeatureBootstrap.presetValues(WorldId.Burning.getVal(), Preset.GMS_LIKE)
                .get(Feature.CHALLENGER_LEAP_WORLD));
    }

    @Test
    public void challengerWorldsOfferTheJobStorySkip() {
        assertEquals(true, WorldFeatureBootstrap.presetValues(WorldId.Challenger.getVal(), Preset.HEROIC)
                .get(Feature.STORY_SKIP));
        assertEquals(false, WorldFeatureBootstrap.presetValues(WorldId.Bera.getVal(), Preset.HEROIC)
                .get(Feature.STORY_SKIP));
    }

    /** GMS v272 lists Challenger (52) and its World Leap world Quanah (40), both Heroic (2226 Login 22:26:51.691). */
    @Test
    public void theShippedWorldsAreChallengerHeroicAndQuanah() {
        File[] files = new File("resources/world").listFiles((dir, name) -> name.endsWith(".properties"));
        Map<Integer, WorldConfig.Descriptor> enabled = Arrays.stream(files).map(WorldConfig::describe)
                .filter(d -> d != null && d.enabled())
                .collect(Collectors.toMap(WorldConfig.Descriptor::worldId, d -> d));
        assertEquals(Set.of(WorldId.Challenger.getVal(), WorldId.Quanah.getVal()), enabled.keySet());
        assertEquals("Challenger", enabled.get(WorldId.Challenger.getVal()).name());
        assertEquals("Quanah", enabled.get(WorldId.Quanah.getVal()).name());
        assertTrue(enabled.values().stream().allMatch(d -> d.type().isHeroic()));
        assertFalse(ChallengerWorld.isClientChallengerWorld(WorldId.Quanah.getVal()));
    }
}
