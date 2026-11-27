package net.swordie.ms.world.field.instance.instancehelper.epic;

import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.EpicDungeonRuns;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Preset;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** One Epic Dungeon runs setting: unlimited by default, official in the GMS-like preset. */
public class EpicDungeonRunsSettingTest {

    @Test
    public void theDefaultIsUnlimited() {
        assertEquals(EpicDungeonRuns.UNLIMITED, ServerFeatures.defaults().get(Feature.EPIC_DUNGEON_RUNS));
        var settings = FeatureOverrides.worldValues(Map.of());
        assertTrue(EpicDungeon.unlimited(settings));
        assertFalse(EpicDungeon.official(settings));
    }

    @Test
    public void theGmsLikePresetKeepsTheOfficialLimits() {
        assertEquals(EpicDungeonRuns.OFFICIAL, Preset.GMS_LIKE.getValues().get(Feature.EPIC_DUNGEON_RUNS));
        var settings = FeatureOverrides.worldValues(Map.of(Feature.EPIC_DUNGEON_RUNS, EpicDungeonRuns.OFFICIAL));
        assertTrue(EpicDungeon.official(settings));
        assertFalse(EpicDungeon.unlimited(settings));
    }

    @Test
    public void everyCharacterWeeklyIsNeitherOfficialNorUnlimited() {
        var settings = FeatureOverrides.worldValues(Map.of(Feature.EPIC_DUNGEON_RUNS, EpicDungeonRuns.PER_CHARACTER));
        assertFalse(EpicDungeon.official(settings));
        assertFalse(EpicDungeon.unlimited(settings));
    }
}
