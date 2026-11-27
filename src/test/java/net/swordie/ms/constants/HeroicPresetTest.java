package net.swordie.ms.constants;

import org.junit.Test;
import java.util.*;
import static net.swordie.ms.constants.ServerFeatures.Feature.*;
import static org.junit.Assert.*;

public class HeroicPresetTest {
    @Test public void heroicArcaneOpensByDefaultWithSavedChoicesPreserved(){
        var defaults=ServerFeatures.resolve(ServerFeatures.Preset.HEROIC,Map.of(),new ArrayList<>());
        assertEquals(true,defaults.get(ARCANE_WEEKLY_MINIGAMES));assertEquals(false,defaults.get(ARCANE_WEEKLY_UNLIMITED));
        var saved=ServerFeatures.resolve(ServerFeatures.Preset.HEROIC,Map.of("arcane_weekly_minigames","0","arcane_weekly_unlimited","1"),new ArrayList<>());
        assertEquals(false,saved.get(ARCANE_WEEKLY_MINIGAMES));assertEquals(true,saved.get(ARCANE_WEEKLY_UNLIMITED));
        assertEquals(false,ServerFeatures.Preset.GMS_LIKE.getValues().get(ARCANE_WEEKLY_MINIGAMES));
    }
    private static final Set<ServerFeatures.Feature> DROP_FEATURES = EnumSet.of(
            EQUIP_DROPS_FOR_KILLER_ONLY, NO_GENERIC_SCROLL_DROPS, NO_RECIPE_DROPS,
            QUEST_DROPS_ONLY_WHILE_NEEDED, NO_MAXED_SYMBOL_DROPS,
            SPELL_TRACE_DROP_CHANCE, SOL_ERDA_ENERGY_CHANCE, SOL_ERDA_FRAGMENT_CHANCE,
            ARCANE_SYMBOL_CHANCE, SACRED_SYMBOL_DROPS, NODESTONE_DROPS, MEDAL_OF_HONOR_CHANCE,
            MOB_CUBE_FLAME_CHANCE, BOSS_SOUL_CHANCE,
            FIELD_BOSS_SOUL_CHANCE, MAGNIFICENT_SOUL_CHANCE, SOUL_SHARD_DROPS, CRA_RUNES,
            PIECE_BOXES, PIECE_BOX_CHANCE, GOLLUX_PENNIES, GOLLUX_COINS, BOSS_CORES_DROPLETS,
            ETERNAL_BOX_DROPS, BOSS_EQUIP_BOOST, CRYSTAL_TOP_PRICE, BOSS_FIRST_CLEAR_ANNOUNCE);

    @Test public void absentDropRowsKeepSwordieDefaults() {
        var actual = ServerFeatures.resolve(ServerFeatures.Preset.HEROIC, Map.of(), new ArrayList<>());
        for (var feature : DROP_FEATURES) assertEquals(feature.getKey(), feature.getDefaultValue(), actual.get(feature));
        assertEquals(DROP_FEATURES, ServerFeatures.preservedHeroicDropFeatures());
        assertEquals(6, actual.get(ARCANE_SYMBOL_CHANCE));
        assertEquals(4, actual.get(CRA_RUNES));
    }

    @Test public void eachSavedDropChoiceSurvivesThePreset() {
        Map<String,String> saved = new HashMap<>();
        for (var feature : DROP_FEATURES) saved.put(feature.getKey(),
                feature.getType() == ServerFeatures.Type.BOOL ? "0" : String.valueOf(feature.getMin()));
        var problems = new ArrayList<String>();
        var actual = ServerFeatures.resolve(ServerFeatures.Preset.HEROIC, saved, problems);
        assertTrue(problems.toString(), problems.isEmpty());
        for (var feature : DROP_FEATURES) assertEquals(feature.getKey(),
                feature.getType() == ServerFeatures.Type.BOOL ? Boolean.FALSE : Integer.valueOf(feature.getMin()), actual.get(feature));
    }

    @Test public void officialEconomyAndFallbackDefaultsApplyOnlyWithoutSavedChoices() {
        var defaults = ServerFeatures.resolve(ServerFeatures.Preset.HEROIC, Map.of(), new ArrayList<>());
        assertEquals(6, defaults.get(HEROIC_MESO_MULTIPLIER));
        assertEquals(5, defaults.get(HEROIC_CRYSTAL_MULTIPLIER));
        for (var f : List.of(HEROIC_MESO_FLAME, HEROIC_CUBE_SHOP, REMOTE_PETS, AUTO_LOOT, AUTO_LOOT_BOSS))
            assertEquals(f.getKey(), true, defaults.get(f));
        for (var f : List.of(HEROIC_MESO_POTENTIAL_RESET, HEROIC_CUSTOM_CUBE_PRICES, REBIRTH,
                JOB_PATHS, STORY_SKIP, CUSTOM_EXP_CURVE, SCROLLS_ALWAYS_SUCCEED, STAR_FORCE_ALWAYS_SUCCEEDS))
            assertEquals(f.getKey(), false, defaults.get(f));
        assertEquals(100, defaults.get(LUCK_BOOST));
        var saved = Map.of("heroic_meso_potential_reset", "1", "heroic_custom_cube_prices", "1",
                "auto_loot", "0", "heroic_meso_multiplier", "9", "boss_equip_boost", "210");
        var actual = ServerFeatures.resolve(ServerFeatures.Preset.HEROIC, saved, new ArrayList<>());
        assertEquals(true, actual.get(HEROIC_MESO_POTENTIAL_RESET));
        assertEquals(true, actual.get(HEROIC_CUSTOM_CUBE_PRICES));
        assertEquals(false, actual.get(AUTO_LOOT));
        assertEquals(9, actual.get(HEROIC_MESO_MULTIPLIER));
        assertEquals(210, actual.get(BOSS_EQUIP_BOOST));
    }

    @Test public void invalidSavedValueReportsTheProblemAndFallsBack() {
        var problems = new ArrayList<String>();
        var actual = ServerFeatures.resolve(ServerFeatures.Preset.HEROIC,
                Map.of("heroic_meso_multiplier", "0", "heroic_crystal_multiplier", "-1"), problems);
        assertEquals(2, problems.size());
        assertEquals(6, actual.get(HEROIC_MESO_MULTIPLIER));
        assertEquals(5, actual.get(HEROIC_CRYSTAL_MULTIPLIER));
        assertEquals(Integer.MAX_VALUE, HEROIC_MESO_MULTIPLIER.parse("2147483647"));
        assertNull(HEROIC_MESO_MULTIPLIER.parse("2147483648"));
    }

    @Test public void existingPresetsAndNoPresetKeepTheirResolution() {
        for (var preset : List.of(ServerFeatures.Preset.SWORDIE_PLUS, ServerFeatures.Preset.GMS_LIKE,
                ServerFeatures.Preset.CASUAL)) {
            assertEquals(preset.getValues(), ServerFeatures.resolve(preset, Map.of(), new ArrayList<>()));
        }
        assertEquals(ServerFeatures.defaults(), ServerFeatures.resolve(null, Map.of(), new ArrayList<>()));
        assertEquals(false, ServerFeatures.Preset.GMS_LIKE.getValues().get(AUTO_LOOT));
        assertEquals(6, ServerFeatures.Preset.GMS_LIKE.getValues().get(ARCANE_SYMBOL_CHANCE));
        assertEquals(true, ServerFeatures.Preset.SWORDIE_PLUS.getValues().get(REBIRTH));
    }
}
