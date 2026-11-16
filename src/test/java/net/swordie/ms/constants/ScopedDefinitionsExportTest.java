package net.swordie.ms.constants;

import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Preset;
import net.swordie.ms.constants.ServerFeatures.Scope;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.settings.WorldFeatureService;
import net.swordie.ms.world.settings.WorldFeatureStore;
import net.swordie.ms.world.settings.WorldFeatureStore.Origin;
import net.swordie.ms.world.settings.WorldFeatureStore.Profile;
import net.swordie.ms.world.settings.WorldInventory;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Test;

import java.sql.SQLException;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static net.swordie.ms.constants.ServerFeatures.Feature.*;
import static org.junit.Assert.*;

/**
 * The exports for Server Control name every setting's scope and every configured world by its number, with that
 * world's own frozen defaults; the old one-server value maps appear only when one world is configured.
 */
public class ScopedDefinitionsExportTest {
    private static final int BERA = WorldId.Bera.getVal();
    private static final int KRONOS = WorldId.Kronos.getVal();
    private static final int AURORA = WorldId.Aurora.getVal();
    private static final int RETAINED = WorldId.Kradia.getVal();
    private static final int CHANNELS = 2;
    private static final int AUTOSAVE = 9;
    private static final WorldFeatureService.Connections NO_DATABASE = () -> {
        throw new SQLException("The export test has no database");
    };
    private static final WorldConfig.Descriptor BERA_FILE =
            new WorldConfig.Descriptor(BERA, "Bera", WorldType.Normal, true, CHANNELS);
    private static final WorldConfig.Descriptor KRONOS_FILE =
            new WorldConfig.Descriptor(KRONOS, "Kronos", WorldType.Reboot, true, CHANNELS);
    private static final WorldConfig.Descriptor AURORA_FILE =
            new WorldConfig.Descriptor(AURORA, "Aurora", WorldType.Normal, false, CHANNELS);

    @After
    public void restore() {
        FeatureOverrides.clear();
    }

    /** Bera came from the old shared settings with its own edit; Kronos started from the Heroic preset. */
    private static Map<Integer, Profile> profiles() {
        Map<Feature, Object> kronos = FeatureOverrides.worldScope(Preset.HEROIC.getValues());
        Map<Feature, Object> beraDefaults = FeatureOverrides.worldScope(ServerFeatures.defaults());
        Map<Feature, Object> bera = new EnumMap<>(beraDefaults);
        bera.put(CUSTOM_EXP_CURVE, !(Boolean) kronos.get(CUSTOM_EXP_CURVE));
        bera.put(MOB_SPAWN_RATE, 150);
        Map<Integer, Profile> profiles = new TreeMap<>();
        profiles.put(BERA, new Profile(BERA, Origin.LEGACY, null, WorldFeatureStore.CATALOGUE_REVISION, 3,
                new FeatureValues(bera), new FeatureValues(beraDefaults)));
        profiles.put(KRONOS, new Profile(KRONOS, Origin.TYPE_PRESET, Preset.HEROIC,
                WorldFeatureStore.CATALOGUE_REVISION, 0, new FeatureValues(kronos), new FeatureValues(kronos)));
        profiles.put(AURORA, new Profile(AURORA, Origin.LEGACY, null, WorldFeatureStore.CATALOGUE_REVISION, 0,
                new FeatureValues(beraDefaults), new FeatureValues(beraDefaults)));
        profiles.put(RETAINED, new Profile(RETAINED, Origin.LEGACY, null, WorldFeatureStore.CATALOGUE_REVISION, 0,
                new FeatureValues(beraDefaults), new FeatureValues(beraDefaults)));
        return profiles;
    }

    private static WorldFeatureService service(WorldConfig.Descriptor... configured) {
        Map<Integer, WorldConfig.Descriptor> files = new HashMap<>();
        for (WorldConfig.Descriptor file : configured) {
            files.put(file.worldId(), file);
        }
        WorldFeatureService service = new WorldFeatureService(NO_DATABASE);
        service.load(profiles(), new WorldInventory.Snapshot(files, Set.of(RETAINED)));
        return service;
    }

    private static Set<Integer> worldIds(JSONObject export) {
        Set<Integer> ids = new HashSet<>();
        for (Object world : export.getJSONArray("worlds")) {
            ids.add(((JSONObject) world).getInt("id"));
        }
        return ids;
    }

    private static JSONObject world(JSONObject export, int worldId) {
        for (Object world : export.getJSONArray("worlds")) {
            if (((JSONObject) world).getInt("id") == worldId) {
                return (JSONObject) world;
            }
        }
        throw new AssertionError("No world " + worldId + " in " + export);
    }

    private static Map<String, String> texts(FeatureValues values) {
        Map<String, String> texts = new HashMap<>();
        values.values().forEach((feature, value) -> texts.put(feature.getKey(), feature.format(value)));
        return texts;
    }

    private static Map<String, Object> map(JSONObject json) {
        return json.toMap();
    }

    private static Set<String> keysOf(Scope scope) {
        Set<String> keys = new HashSet<>();
        for (Feature feature : Feature.values()) {
            if (feature.getScope() == scope) {
                keys.add(feature.getKey());
            }
        }
        return keys;
    }

    @Test
    public void severalWorldsAreExportedByNumberWithoutServerWideGameplayValues() {
        FeatureOverrides.set(Map.of(AUTOSAVE_MINUTES, AUTOSAVE));
        WorldFeatureService service = service(BERA_FILE, KRONOS_FILE);
        JSONObject definitions = DefinitionsExport.definitions(service);
        JSONObject active = DefinitionsExport.active(service);

        assertEquals(2, definitions.getInt("version"));
        assertEquals(2, active.getInt("version"));
        Set<Integer> exportedWorldIds = worldIds(definitions);
        assertEquals(Set.of(1, 45), exportedWorldIds);
        assertEquals(Set.of(1, 45), worldIds(active));

        for (Object row : definitions.getJSONArray("features")) {
            JSONObject feature = (JSONObject) row;
            Feature f = Feature.getByKey(feature.getString("key"));
            assertEquals(f.getKey(), f.getScope().name().toLowerCase(Locale.ROOT), feature.getString("scope"));
            // a world setting's reset value is each world's own, so the shared list has none
            assertEquals(f.getKey(), f.getScope() == Scope.SERVER, feature.has("default"));
        }
        assertEquals(keysOf(Scope.SERVER), new HashSet<>(definitions.getJSONObject("server").getJSONArray("features")
                .toList()));
        assertEquals(keysOf(Scope.SERVER), definitions.getJSONObject("server").getJSONObject("defaults").keySet());

        Map<Integer, Profile> profiles = profiles();
        JSONObject bera = world(definitions, BERA);
        JSONObject kronos = world(definitions, KRONOS);
        assertEquals("Bera", bera.getString("name"));
        assertEquals("interactive", bera.getString("type"));
        assertEquals("heroic", kronos.getString("type"));
        assertTrue(kronos.getBoolean("enabled"));
        assertEquals(texts(profiles.get(BERA).defaults()), map(bera.getJSONObject("defaults")));
        assertEquals(texts(profiles.get(KRONOS).defaults()), map(kronos.getJSONObject("defaults")));
        assertNotEquals(map(bera.getJSONObject("defaults")), map(kronos.getJSONObject("defaults")));

        boolean multiWorldExportHasLegacyGameplayProjection = active.has("values") || active.has("atBoot");
        assertFalse(multiWorldExportHasLegacyGameplayProjection);
        JSONObject server = active.getJSONObject("server");
        assertEquals(keysOf(Scope.SERVER), server.getJSONObject("values").keySet());
        assertEquals(keysOf(Scope.SERVER), server.getJSONObject("atBoot").keySet());
        assertEquals(String.valueOf(AUTOSAVE), server.getJSONObject("values").getString(AUTOSAVE_MINUTES.getKey()));
        assertEquals(texts(profiles.get(BERA).saved()), map(world(active, BERA).getJSONObject("values")));
        assertEquals(texts(profiles.get(KRONOS).saved()), map(world(active, KRONOS).getJSONObject("values")));
        assertEquals(texts(profiles.get(BERA).saved()), map(world(active, BERA).getJSONObject("saved")));
        assertEquals(3, world(active, BERA).getLong("revision"));
        assertEquals(WorldFeatureService.ApplyStatus.APPLIED.name(), world(active, BERA).getString("status"));
        assertEquals(ServerRates.Rate.values().length, active.getJSONObject("rates").length());
    }

    @Test
    public void oneConfiguredWorldAlsoGetsTheVersionOneProjection() {
        FeatureOverrides.set(Map.of(AUTOSAVE_MINUTES, AUTOSAVE));
        WorldFeatureService service = service(KRONOS_FILE);
        JSONObject definitions = DefinitionsExport.definitions(service);
        JSONObject active = DefinitionsExport.active(service);
        Profile kronos = profiles().get(KRONOS);

        assertEquals(Set.of(KRONOS), worldIds(definitions));
        Map<String, String> expectedValues = texts(kronos.saved());
        expectedValues.put(AUTOSAVE_MINUTES.getKey(), String.valueOf(AUTOSAVE));
        for (Feature shared : Feature.values()) {
            if (shared.getScope() == Scope.SERVER && shared != AUTOSAVE_MINUTES) {
                expectedValues.put(shared.getKey(), shared.format(ServerFeatures.get(shared)));
            }
        }
        assertEquals(expectedValues, map(active.getJSONObject("values")));
        assertEquals(keysOf(Scope.WORLD).size() + keysOf(Scope.SERVER).size(),
                active.getJSONObject("atBoot").length());
        Map<String, String> defaults = texts(kronos.defaults());
        for (Object row : definitions.getJSONArray("features")) {
            JSONObject feature = (JSONObject) row;
            Feature f = Feature.getByKey(feature.getString("key"));
            String expected = f.getScope() == Scope.WORLD ? defaults.get(f.getKey()) : f.format(f.getDefaultValue());
            assertEquals(f.getKey(), expected, feature.getString("default"));
        }
    }

    @Test
    public void aDisabledWorldFileCountsAsAConfiguredWorld() {
        WorldFeatureService service = service(BERA_FILE, AURORA_FILE);
        JSONObject definitions = DefinitionsExport.definitions(service);
        JSONObject active = DefinitionsExport.active(service);

        assertEquals(Set.of(BERA, AURORA), worldIds(definitions));
        assertFalse(world(definitions, AURORA).getBoolean("enabled"));
        assertEquals(WorldFeatureService.ApplyStatus.WAITING_FOR_START.name(),
                world(active, AURORA).getString("status"));
        assertFalse(active.has("values"));
        assertFalse(active.has("atBoot"));
    }

    @Test
    public void withoutAServerOnlyTheCatalogueIsExported() {
        JSONObject definitions = DefinitionsExport.definitions(null);

        assertEquals(2, definitions.getInt("version"));
        assertEquals(new JSONArray().toList(), definitions.getJSONArray("worlds").toList());
        assertEquals(Feature.values().length, definitions.getJSONArray("features").length());
        assertEquals(ServerFeatures.Preset.values().length, definitions.getJSONObject("presets").length());
    }

    @Test
    public void unscopedReadsAreForServerSettingsOnly() {
        FeatureOverrides.setWorld(BERA, Map.of(CUSTOM_EXP_CURVE, true));
        FeatureOverrides.set(Map.of(AUTOSAVE_MINUTES, AUTOSAVE));

        assertThrows(IllegalArgumentException.class, () -> ServerFeatures.on(CUSTOM_EXP_CURVE));
        for (Feature world : List.of(CUSTOM_EXP_CURVE, MOB_SPAWN_RATE, NEW_PLAYER_MODE, LUCK_BOOST)) {
            assertThrows(world.getKey(), IllegalArgumentException.class, () -> ServerFeatures.get(world));
            assertThrows(world.getKey(), IllegalArgumentException.class, () -> ServerFeatures.on(world));
            assertThrows(world.getKey(), IllegalArgumentException.class, () -> ServerFeatures.getInt(world));
            assertThrows(world.getKey(), IllegalArgumentException.class, () -> ServerFeatures.choice(world));
            assertThrows(world.getKey(), IllegalArgumentException.class, () -> ServerFeatures.getAtBoot(world));
        }
        // the shared settings still read without a world, and world 0 is a world like any other
        assertEquals(AUTOSAVE, ServerFeatures.getInt(AUTOSAVE_MINUTES));
        assertTrue(ServerFeatures.getAtBoot(AUTOSAVE_MINUTES) instanceof Integer);
        assertEquals(RESET_TIME_ZONE.getDefaultValue(), ServerFeatures.get(RESET_TIME_ZONE));
        assertTrue(ServerFeatures.getAtBoot(RESET_TIME_ZONE) instanceof String);
        assertTrue(ServerFeatures.forWorld(BERA).on(CUSTOM_EXP_CURVE));
        FeatureOverrides.setWorld(WorldId.Scania.getVal(), Map.of(CUSTOM_EXP_CURVE, false));
        assertFalse(ServerFeatures.forWorld(WorldId.Scania.getVal()).on(CUSTOM_EXP_CURVE));
    }
}
