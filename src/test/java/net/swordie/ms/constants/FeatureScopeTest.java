package net.swordie.ms.constants;

import net.swordie.ms.world.WorldType;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static net.swordie.ms.constants.ServerFeatures.Feature.*;
import static org.junit.Assert.*;

public class FeatureScopeTest {
    @Test
    public void explicitScopesAndLegacyResolution() {
        Set<ServerFeatures.Feature> serverScopedFeatures = EnumSet.noneOf(ServerFeatures.Feature.class);
        for (ServerFeatures.Feature feature : ServerFeatures.Feature.values()) {
            if (feature.getScope() == ServerFeatures.Scope.SERVER) {
                serverScopedFeatures.add(feature);
            } else {
                assertEquals(ServerFeatures.Scope.WORLD, feature.getScope());
            }
        }
        // the server's own: a connection has no world before login, and account-less loaded characters are saved too
        assertEquals(Set.of(AUTOSAVE_MINUTES, RESET_TIME_ZONE, CONNECTION_IDLE_SECONDS, ATOMIC_CHAR_SAVE),
                serverScopedFeatures);
        List<ServerFeatures.Preset> presets = new ArrayList<>(List.of(ServerFeatures.Preset.values()));
        presets.add(null);
        Map<String, String> raw = Map.of("auto_loot", "off", "mob_spawn_rate", "125",
                "new_player_mode", "EXPRESS", "autosave_minutes", "9", "reset_time_zone", "UTC",
                "luck_boost", "invalid", "unknown_legacy_key", "keep");
        for (ServerFeatures.Preset preset : presets) {
            Map<ServerFeatures.Feature, Object> legacyAllValues = new EnumMap<>(preset == null
                    ? ServerFeatures.defaults() : preset.getValues());
            assertEquals(legacyAllValues, ServerFeatures.resolve(preset, Map.of(), new ArrayList<>()));
            legacyAllValues.put(AUTO_LOOT, false);
            legacyAllValues.put(MOB_SPAWN_RATE, 125);
            legacyAllValues.put(NEW_PLAYER_MODE, "express");
            legacyAllValues.put(AUTOSAVE_MINUTES, 9);
            legacyAllValues.put(RESET_TIME_ZONE, "UTC");
            List<String> problems = new ArrayList<>();
            assertEquals(legacyAllValues, ServerFeatures.resolve(preset, raw, problems));
            assertEquals(List.of("luck_boost has an invalid value (invalid)"), problems);
        }
        assertEquals("keep", raw.get("unknown_legacy_key"));
    }

    @Test
    public void applicabilityFollowsMechanicsRatherThanHeroicPrefix() {
        for (ServerFeatures.Feature feature : List.of(HEROIC_FAMILIAR_OFFICIAL_LIKE,
                HEROIC_ARTIFACT_STARTING_POINTS, HEROIC_MESO_MULTIPLIER, HEROIC_CRYSTAL_MULTIPLIER,
                HEROIC_BOSS_MIN_DAMAGE,
                HEROIC_CUBE_SHOP, HEROIC_CUSTOM_CUBE_PRICES, STORY_SKIP)) {
            assertTrue(feature.getKey(), feature.isApplicableTo(WorldType.Reboot));
            assertFalse(feature.getKey(), feature.isApplicableTo(WorldType.Normal));
        }
        for (ServerFeatures.Feature feature : List.of(AUTO_LOOT, NEW_PLAYER_MODE,
                HEROIC_MESO_FLAME, HEROIC_MESO_POTENTIAL_RESET)) {
            assertTrue(feature.getKey(), feature.isApplicableTo(WorldType.Normal));
            assertTrue(feature.getKey(), feature.isApplicableTo(WorldType.Reboot));
        }
    }

    @Test
    public void snapshotRejectsMissingOrSharedValues() {
        Map<ServerFeatures.Feature, Object> values = worldDefaults();
        values.remove(AUTO_LOOT);
        assertThrows(IllegalArgumentException.class, () -> new FeatureValues(values));
        values.put(AUTO_LOOT, false);
        values.put(AUTOSAVE_MINUTES, 5);
        assertThrows(IllegalArgumentException.class, () -> new FeatureValues(values));
        values.remove(AUTOSAVE_MINUTES);
        FeatureValues snapshot = new FeatureValues(values);
        assertThrows(IllegalArgumentException.class, () -> snapshot.get(AUTOSAVE_MINUTES));
        assertThrows(IllegalArgumentException.class, () -> snapshot.on(RESET_TIME_ZONE));
        assertThrows(IllegalArgumentException.class, () -> snapshot.getInt(AUTOSAVE_MINUTES));
        assertThrows(IllegalArgumentException.class, () -> snapshot.choice(RESET_TIME_ZONE));
        assertThrows(UnsupportedOperationException.class, () -> snapshot.values().clear());
        values.put(AUTO_LOOT, true);
        assertEquals(false, snapshot.get(AUTO_LOOT));
        values.clear();
        assertEquals(false, snapshot.values().get(AUTO_LOOT));
    }

    @Test
    public void snapshotValidatesTypedValuesAndRetainsTypedReadSemantics() {
        Map<ServerFeatures.Feature, Object> values = worldDefaults();
        values.put(AUTO_LOOT, true);
        values.put(MOB_SPAWN_RATE, 125);
        values.put(NEW_PLAYER_MODE, "classic");
        FeatureValues snapshot = new FeatureValues(values);
        assertTrue(snapshot.on(AUTO_LOOT));
        assertEquals(125, snapshot.getInt(MOB_SPAWN_RATE));
        assertEquals("classic", snapshot.choice(NEW_PLAYER_MODE));
        assertFalse(snapshot.on(MOB_SPAWN_RATE));
        assertEquals(0, snapshot.getInt(AUTO_LOOT));
        assertEquals("", snapshot.choice(AUTO_LOOT));
        for (Object invalid : List.of("125", 125L, 401, true)) {
            values.put(MOB_SPAWN_RATE, invalid);
            assertThrows(IllegalArgumentException.class, () -> new FeatureValues(values));
        }
        values.put(MOB_SPAWN_RATE, 125);
        values.put(NEW_PLAYER_MODE, "unknown");
        assertThrows(IllegalArgumentException.class, () -> new FeatureValues(values));
        values.put(NEW_PLAYER_MODE, "classic");
        values.put(AUTO_LOOT, null);
        assertThrows(IllegalArgumentException.class, () -> new FeatureValues(values));
        values.put(AUTO_LOOT, true);
        values.put(null, true);
        assertThrows(IllegalArgumentException.class, () -> new FeatureValues(values));
    }

    @Test
    public void overridesRestorePriorActiveAndBootSnapshots() throws Exception {
        Field active = ServerFeatures.class.getDeclaredField("active");
        Field atBoot = ServerFeatures.class.getDeclaredField("atBoot");
        active.setAccessible(true);
        atBoot.setAccessible(true);
        Object previousActive = active.get(null);
        Object previousBoot = atBoot.get(null);
        Map<ServerFeatures.Feature, Object> priorActive = new EnumMap<>(ServerFeatures.defaults());
        priorActive.put(AUTOSAVE_MINUTES, 3);
        Map<ServerFeatures.Feature, Object> priorBoot = new EnumMap<>(ServerFeatures.defaults());
        priorBoot.put(AUTOSAVE_MINUTES, 7);
        try {
            active.set(null, priorActive);
            atBoot.set(null, priorBoot);
            FeatureOverrides.set(Map.of(AUTOSAVE_MINUTES, 9));
            assertEquals(9, ServerFeatures.getInt(AUTOSAVE_MINUTES));
            FeatureOverrides.set(Map.of(AUTOSAVE_MINUTES, 9, RESET_TIME_ZONE, "Europe/Paris"));
            assertEquals("Europe/Paris", ServerFeatures.get(RESET_TIME_ZONE));
            // a world setting has no server-wide value to override
            assertThrows(IllegalArgumentException.class, () -> FeatureOverrides.set(Map.of(AUTO_LOOT, true)));
            atBoot.set(null, ServerFeatures.defaults());
            FeatureOverrides.clear();
            assertSame(priorActive, active.get(null));
            assertSame(priorBoot, atBoot.get(null));
            FeatureOverrides.clear();
            assertSame(priorActive, active.get(null));
        } finally {
            FeatureOverrides.clear();
            active.set(null, previousActive);
            atBoot.set(null, previousBoot);
        }
    }

    private Map<ServerFeatures.Feature, Object> worldDefaults() {
        Map<ServerFeatures.Feature, Object> values = new HashMap<>(ServerFeatures.defaults());
        values.keySet().removeIf(feature -> feature.getScope() == ServerFeatures.Scope.SERVER);
        return values;
    }
}
